// Minimal headless-Chrome driver over the DevTools protocol (no npm packages needed; Node 22+).
import { spawn } from 'node:child_process'
import { mkdtempSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'

const sleep = (ms) => new Promise((r) => setTimeout(r, ms))

export const DEFAULT_CHROME = '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome'

export async function launchChrome({ chromePath = process.env.CHROME_PATH ?? DEFAULT_CHROME, port = 9333 } = {}) {
  const profile = mkdtempSync(join(tmpdir(), 'tta-chrome-'))
  const proc = spawn(
    chromePath,
    [
      '--headless=new',
      `--remote-debugging-port=${port}`,
      `--user-data-dir=${profile}`,
      '--no-first-run',
      '--no-default-browser-check',
      '--window-size=1280,900',
      'about:blank',
    ],
    { stdio: 'ignore' },
  )
  for (let i = 0; i < 150; i++) {
    try {
      const list = await (await fetch(`http://127.0.0.1:${port}/json/list`)).json()
      const page = list.find((t) => t.type === 'page')
      if (page) {
        const p = await Page.connect(page.webSocketDebuggerUrl)
        p.close = async () => {
          p.ws.close()
          proc.kill()
          await sleep(300)
          rmSync(profile, { recursive: true, force: true })
        }
        return p
      }
    } catch {
      /* not up yet */
    }
    await sleep(100)
  }
  proc.kill()
  throw new Error('Chrome did not start')
}

export class Page {
  static async connect(wsUrl) {
    const ws = new WebSocket(wsUrl)
    await new Promise((res, rej) => {
      ws.onopen = res
      ws.onerror = rej
    })
    const p = new Page(ws)
    await p.send('Page.enable')
    await p.send('Runtime.enable')
    return p
  }

  constructor(ws) {
    this.ws = ws
    this.nextId = 0
    this.pending = new Map()
    ws.onmessage = (event) => {
      const msg = JSON.parse(event.data)
      if (msg.id && this.pending.has(msg.id)) {
        const { res, rej } = this.pending.get(msg.id)
        this.pending.delete(msg.id)
        if (msg.error) rej(new Error(msg.error.message))
        else res(msg.result)
      }
    }
  }

  send(method, params = {}) {
    const id = ++this.nextId
    this.ws.send(JSON.stringify({ id, method, params }))
    return new Promise((res, rej) => this.pending.set(id, { res, rej }))
  }

  async eval(expression) {
    const r = await this.send('Runtime.evaluate', { expression, awaitPromise: true, returnByValue: true })
    if (r.exceptionDetails) throw new Error(r.exceptionDetails.exception?.description ?? r.exceptionDetails.text)
    return r.result.value
  }

  async goto(url) {
    await this.send('Page.navigate', { url })
    await sleep(200)
    await this.waitFor(`document.readyState === 'complete'`)
  }

  async reload() {
    await this.send('Page.reload', {})
    await sleep(200)
    await this.waitFor(`document.readyState === 'complete'`)
  }

  async waitFor(expression, timeout = 10000) {
    const start = Date.now()
    let last
    while (Date.now() - start < timeout) {
      try {
        if (await this.eval(`!!(${expression})`)) return
      } catch (e) {
        last = e
      }
      await sleep(100)
    }
    throw new Error(`Timed out waiting for: ${expression}${last ? ` (${last.message})` : ''}`)
  }

  /** Sets an input the way React expects (native setter + input event). */
  async fill(selector, value) {
    await this.waitFor(`document.querySelector(${JSON.stringify(selector)})`)
    await this.eval(`(() => {
      const el = document.querySelector(${JSON.stringify(selector)});
      const setter = Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set;
      setter.call(el, ${JSON.stringify(value)});
      el.dispatchEvent(new Event('input', { bubbles: true }));
      return true;
    })()`)
  }

  async click(selector) {
    await this.waitFor(`document.querySelector(${JSON.stringify(selector)})`)
    await this.eval(`document.querySelector(${JSON.stringify(selector)}).click()`)
  }

  async clickText(tag, text) {
    const expr = `[...document.querySelectorAll(${JSON.stringify(tag)})].find(e => e.textContent.trim() === ${JSON.stringify(text)})`
    await this.waitFor(expr)
    await this.eval(`${expr}.click()`)
  }

  async text(selector) {
    return this.eval(`(document.querySelector(${JSON.stringify(selector)})?.textContent ?? '').trim()`)
  }

  async texts(selector) {
    return this.eval(`[...document.querySelectorAll(${JSON.stringify(selector)})].map(e => e.textContent.trim())`)
  }

  async path() {
    return this.eval('location.pathname')
  }

  async screenshot(file) {
    await sleep(150)
    const r = await this.send('Page.captureScreenshot', { format: 'png' })
    writeFileSync(file, Buffer.from(r.data, 'base64'))
  }
}
