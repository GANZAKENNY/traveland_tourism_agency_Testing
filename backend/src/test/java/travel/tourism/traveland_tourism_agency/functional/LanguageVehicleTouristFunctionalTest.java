package travel.tourism.traveland_tourism_agency.functional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.jayway.jsonpath.JsonPath;

import travel.tourism.traveland_tourism_agency.support.ApiTestSupport;

/** FT-01 to FT-11: report sections 5.1 (language and vehicle) and 5.2 (tourist). */
class LanguageVehicleTouristFunctionalTest extends ApiTestSupport {

    // ------------------------------------------------------------ 5.1

    @Test
    @DisplayName("FT-01 (SF01) create language Swahili: created, stored with an id")
    void ft01_createLanguage() throws Exception {
        String response = body(postJson("/api/languages/save", "{\"name\":\"Swahili\"}").andExpect(status().isCreated()));

        getJson("/api/languages/all").andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name == 'Swahili')].id").isNotEmpty());
        // note for the report: the response body is a confirmation message, not the record
        System.out.println("[FT-01] create response body: " + response);
    }

    @Test
    @DisplayName("FT-02 (SF02) list, get, rename and delete a language by id")
    void ft02_languageCrud() throws Exception {
        UUID id = createLanguage("Swahili");

        getJson("/api/languages/all").andExpect(jsonPath("$[*].id").value(org.hamcrest.Matchers.hasItem(id.toString())));
        getJson("/api/languages/" + id).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Swahili"));
        putJson("/api/languages/update/" + id, "{\"name\":\"Kiswahili\"}").andExpect(status().isOk());
        getJson("/api/languages/" + id).andExpect(jsonPath("$.name").value("Kiswahili"));
        deleteUrl("/api/languages/delete/" + id).andExpect(status().isOk());
        getJson("/api/languages/" + id).andExpect(status().isNotFound());
        getJson("/api/languages/all").andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("FT-03 (SF02, SF11) get, update and delete a language id that does not exist: not found, no change")
    void ft03_unknownLanguage() throws Exception {
        createLanguage("English");
        String missing = UUID.randomUUID().toString();

        getJson("/api/languages/" + missing).andExpect(status().isNotFound());
        putJson("/api/languages/update/" + missing, "{\"name\":\"Other\"}").andExpect(status().isNotFound());
        deleteUrl("/api/languages/delete/" + missing).andExpect(status().isNotFound());
        // the literal id 9999 is not a UUID: reported as a bad request, not a server error
        getJson("/api/languages/9999").andExpect(status().isBadRequest());
        assertThat(languages.findAll()).singleElement().satisfies(l -> assertThat(l.getName()).isEqualTo("English"));
    }

    @Test
    @DisplayName("FT-04a (SF03, SF04) create, get, update and delete vehicle FL-003; fleet number is unique")
    void ft04a_vehicleCrud() throws Exception {
        UUID id = createVehicle(3, "Land Cruiser");

        getJson("/api/vehicles/" + id).andExpect(status().isOk()).andExpect(jsonPath("$.fleetNumber").value(3));
        putJson("/api/vehicles/update/" + id, "{\"fleetNumber\":3,\"name\":\"Land Cruiser V8\"}").andExpect(status().isOk());
        getJson("/api/vehicles/" + id).andExpect(jsonPath("$.name").value("Land Cruiser V8"));
        postJson("/api/vehicles/save", "{\"fleetNumber\":3,\"name\":\"Duplicate\"}").andExpect(status().isConflict());
        deleteUrl("/api/vehicles/delete/" + id).andExpect(status().isOk());
        getJson("/api/vehicles/" + id).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("FT-04b (SF04) get a vehicle by its fleet number (report: operations by fleet number)")
    void ft04b_vehicleByFleetNumber() throws Exception {
        createVehicle(3, "Land Cruiser");

        getJson("/api/vehicles/3").andExpect(status().isOk()).andExpect(jsonPath("$.fleetNumber").value(3))
                .andExpect(jsonPath("$.name").value("Land Cruiser"));
        getJson("/api/vehicles/99").andExpect(status().isNotFound());
        getJson("/api/vehicles/not-a-number").andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("FT-05 (SF05) FL-001 assigned; free vehicles are exactly FL-002 and FL-003")
    void ft05_freeVehicles() throws Exception {
        createVehicle(1, "Vehicle 1");
        createVehicle(2, "Vehicle 2");
        createVehicle(3, "Vehicle 3");
        createGuide("G1", 1);

        List<Integer> free = JsonPath.read(body(getJson("/api/vehicles/free").andExpect(status().isOk())),
                "$[*].fleetNumber");
        assertThat(free).containsExactly(2, 3);
    }

    @Test
    @DisplayName("FT-06 (SF06) English and French assigned; unused languages are Kinyarwanda and Swahili")
    void ft06_unusedLanguages() throws Exception {
        UUID english = createLanguage("English");
        UUID french = createLanguage("French");
        createLanguage("Kinyarwanda");
        createLanguage("Swahili");
        createGuide("G1", null, english);
        createGuide("G2", null, french);

        List<String> unused = JsonPath.read(body(getJson("/api/languages/unused").andExpect(status().isOk())), "$[*].name");
        assertThat(unused).containsExactlyInAnyOrder("Kinyarwanda", "Swahili");
    }

    // ------------------------------------------------------------ 5.2

    @Test
    @DisplayName("FT-07 (SF07) create tourist with new passport PTEST0006: created and stored")
    void ft07_createTourist() throws Exception {
        postJson("/api/tourists/save", touristJson("Grace", "Mukamana", "PTEST0006", "Rwandan"))
                .andExpect(status().isCreated());

        getJson("/api/tourists/all").andExpect(jsonPath("$[0].passportNumber").value("PTEST0006"))
                .andExpect(jsonPath("$[0].id").isNotEmpty());
    }

    @Test
    @DisplayName("FT-08 (SF09) duplicate passport PTEST0001 rejected; tourist count unchanged")
    void ft08_duplicatePassport() throws Exception {
        createTourist("PTEST0001", "Alice", "Uwase", "Rwandan");

        postJson("/api/tourists/save", touristJson("Other", "Person", "PTEST0001", "Kenyan"))
                .andExpect(status().isConflict());
        assertThat(tourists.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("FT-09 (SF08) list, get, update and delete a tourist by id")
    void ft09_touristCrud() throws Exception {
        UUID id = createTourist("PTEST0001", "Alice", "Uwase", "Rwandan");

        getJson("/api/tourists/all").andExpect(jsonPath("$", hasSize(1)));
        getJson("/api/tourists/" + id).andExpect(status().isOk()).andExpect(jsonPath("$.firstName").value("Alice"));
        putJson("/api/tourists/update/" + id, touristJson("Alice", "Uwimana", "PTEST0001", "Rwandan"))
                .andExpect(status().isOk());
        getJson("/api/tourists/" + id).andExpect(jsonPath("$.lastName").value("Uwimana"));
        deleteUrl("/api/tourists/delete/" + id).andExpect(status().isOk());
        getJson("/api/tourists/" + id).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("FT-10 (SF10, SF26) nationality Kenyan returns only Kenyans; Japanese returns an empty list")
    void ft10_byNationality() throws Exception {
        createTourist("PTEST0001", "Alice", "Uwase", "Rwandan");
        createTourist("PTEST0002", "Brian", "Otieno", "Kenyan");
        createTourist("PTEST0003", "Carol", "Wanjiru", "Kenyan");
        createTourist("PTEST0004", "Denis", "Dubois", "French");

        List<String> kenyan = JsonPath.read(body(getJson("/api/tourists/by-nationality?nationality=Kenyan")
                .andExpect(status().isOk())), "$[*].nationality");
        assertThat(kenyan).hasSize(2).containsOnly("Kenyan");
        getJson("/api/tourists/by-nationality?nationality=Japanese").andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    @DisplayName("FT-11 (SF11) missing passport, blank name, unknown id: an error each, nothing saved")
    void ft11_invalidTourist() throws Exception {
        postJson("/api/tourists/save", "{\"firstName\":\"Alice\",\"lastName\":\"Uwase\",\"nationality\":\"Rwandan\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.passportNumber").exists());
        postJson("/api/tourists/save", touristJson("", "Uwase", "PTEST0007", "Rwandan"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.firstName").exists());
        getJson("/api/tourists/" + UUID.randomUUID()).andExpect(status().isNotFound());
        assertThat(tourists.count()).isZero();
    }
}
