export default function Button({ variant = 'primary', size, loading, children, className = '', ...props }) {
  const classes = ['btn', `btn-${variant}`, size ? `btn-${size}` : '', className].filter(Boolean).join(' ')
  return (
    <button className={classes} disabled={loading || props.disabled} {...props}>
      {loading ? 'Please wait…' : children}
    </button>
  )
}
