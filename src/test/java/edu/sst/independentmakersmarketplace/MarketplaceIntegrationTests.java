package edu.sst.independentmakersmarketplace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MarketplaceIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ObjectMapper objectMapper;

	@Autowired
	private ProductRepository productRepository;

	@Autowired
	private SellerProfileRepository sellerProfileRepository;

	@BeforeEach
	void cleanDatabase() {
		productRepository.deleteAll();
		sellerProfileRepository.deleteAll();
	}

	@Test
	void lab02SampleWorkflowWorksWithPaginatedCollections() throws Exception {
		MvcResult sellerResult = mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "Clay Studio",
								  "email": "clay@example.test",
								  "description": "Makes ceramic kitchenware",
								  "tags": ["ceramics"]
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(header().exists("Location"))
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.shopName").value("Clay Studio"))
				.andExpect(jsonPath("$.email").value("clay@example.test"))
				.andExpect(jsonPath("$.description").value("Makes ceramic kitchenware"))
				.andExpect(jsonPath("$.tags", contains("ceramics")))
				.andReturn();

		long sellerId = readId(sellerResult);

		MvcResult productResult = mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Glazed tea mug",
								  "description": "Handmade blue stoneware mug",
								  "tags": ["drinkware"],
								  "ownerId": %d
								}
								""".formatted(sellerId)))
				.andExpect(status().isCreated())
				.andExpect(header().exists("Location"))
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.name").value("Glazed tea mug"))
				.andExpect(jsonPath("$.description").value("Handmade blue stoneware mug"))
				.andExpect(jsonPath("$.tags", contains("drinkware")))
				.andExpect(jsonPath("$.ownerId").value(sellerId))
				.andExpect(jsonPath("$.owner").doesNotExist())
				.andReturn();

		long productId = readId(productResult);

		// Search seller by ceramics (paginated response)
		mockMvc.perform(get("/api/profiles/search").param("tag", "ceramics"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(10))
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.totalPages").value(1))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true))
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].id").value(sellerId))
				.andExpect(jsonPath("$.content[0].shopName").value("Clay Studio"));

		// Search listing by drinkware (paginated response)
		mockMvc.perform(get("/api/listings/search").param("tag", "drinkware"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].id").value(productId))
				.andExpect(jsonPath("$.content[0].name").value("Glazed tea mug"));

		// Retrieve listings by owner (paginated response)
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", sellerId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.content", hasSize(1)))
				.andExpect(jsonPath("$.content[0].id").value(productId))
				.andExpect(jsonPath("$.content[0].ownerId").value(sellerId));
	}

	@Test
	void sellerProfileAndProductCrudAndTrimmingWorkCorrectly() throws Exception {
		// Create seller with surrounding whitespace and duplicate tags (client id ignored)
		MvcResult created = mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "id": 9999,
								  "shopName": "  Clay Studio  ",
								  "email": "  CLAY@Example.Test  ",
								  "description": "  Makes ceramic kitchenware  ",
								  "tags": [" Ceramics ", "ceramics", " homeware "]
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.shopName").value("Clay Studio"))
				.andExpect(jsonPath("$.email").value("clay@example.test"))
				.andExpect(jsonPath("$.description").value("Makes ceramic kitchenware"))
				.andExpect(jsonPath("$.tags", contains("Ceramics", "homeware")))
				.andReturn();

		long sellerId = readId(created);
		assertThat(sellerId).isNotEqualTo(9999L);

		// Empty tags array is valid on POST
		long emptyTagSellerId = createSeller("Minimal Shop", "minimal@example.test", "Simple handmade goods");

		mockMvc.perform(get("/api/profiles/{id}", emptyTagSellerId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tags", hasSize(0)));

		// Replace seller preserves ID
		mockMvc.perform(put("/api/profiles/{id}", sellerId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "Kiln & Clay",
								  "email": "HELLO@kilnclay.test",
								  "description": "Wheel-thrown stoneware pieces",
								  "tags": ["stoneware", "pottery"]
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(sellerId))
				.andExpect(jsonPath("$.shopName").value("Kiln & Clay"))
				.andExpect(jsonPath("$.email").value("hello@kilnclay.test"))
				.andExpect(jsonPath("$.tags", contains("stoneware", "pottery")));

		// Product CRUD
		long productId = createProduct("Glazed tea mug", "Blue stoneware mug", sellerId, "drinkware", "mug");
		mockMvc.perform(put("/api/listings/{id}", productId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Speckled tea mug",
								  "description": "Updated matte glaze mug",
								  "tags": [],
								  "ownerId": %d
								}
								""".formatted(emptyTagSellerId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(productId))
				.andExpect(jsonPath("$.name").value("Speckled tea mug"))
				.andExpect(jsonPath("$.tags", hasSize(0)))
				.andExpect(jsonPath("$.ownerId").value(emptyTagSellerId));
	}

	@Test
	void patchSemanticsDistinguishOmittedFromExplicitNullAndPreventPartialWrites() throws Exception {
		long sellerId = createSeller("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", "ceramics", "clay");
		long otherSellerId = createSeller("Oak Workshop", "oak@example.test", "Hand-turned wooden bowls", "wood");
		long productId = createProduct("Glazed tea mug", "Handmade blue stoneware mug", sellerId, "drinkware", "mug");

		// Empty PATCH object is a valid no-op
		mockMvc.perform(patch("/api/profiles/{id}", sellerId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shopName").value("Clay Studio"))
				.andExpect(jsonPath("$.email").value("clay@example.test"))
				.andExpect(jsonPath("$.tags", contains("ceramics", "clay")));

		mockMvc.perform(patch("/api/listings/{id}", productId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Glazed tea mug"))
				.andExpect(jsonPath("$.ownerId").value(sellerId));

		// Partial update keeps omitted fields unchanged
		mockMvc.perform(patch("/api/profiles/{id}", sellerId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "Kiln Studio"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shopName").value("Kiln Studio"))
				.andExpect(jsonPath("$.email").value("clay@example.test"))
				.andExpect(jsonPath("$.description").value("Makes ceramic kitchenware"))
				.andExpect(jsonPath("$.tags", contains("ceramics", "clay")));

		// Explicit nulls MUST return 400 with field errors
		for (String payload : List.of(
				"{\"shopName\": null}",
				"{\"email\": null}",
				"{\"description\": null}",
				"{\"tags\": null}"
		)) {
			mockMvc.perform(patch("/api/profiles/{id}", sellerId)
							.contentType(MediaType.APPLICATION_JSON)
							.content(payload))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.status").value(400))
					.andExpect(jsonPath("$.path").value("/api/profiles/" + sellerId))
					.andExpect(jsonPath("$.errors").isNotEmpty());
		}

		for (String payload : List.of(
				"{\"name\": null}",
				"{\"description\": null}",
				"{\"tags\": null}",
				"{\"ownerId\": null}"
		)) {
			mockMvc.perform(patch("/api/listings/{id}", productId)
							.contentType(MediaType.APPLICATION_JSON)
							.content(payload))
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.status").value(400))
					.andExpect(jsonPath("$.path").value("/api/listings/" + productId))
					.andExpect(jsonPath("$.errors").isNotEmpty());
		}

		// Multi-field PATCH with one invalid field (duplicate email) commits NO changes
		mockMvc.perform(patch("/api/profiles/{id}", sellerId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "Should Not Persist",
								  "email": "OAK@EXAMPLE.TEST"
								}
								"""))
				.andExpect(status().isConflict());

		mockMvc.perform(get("/api/profiles/{id}", sellerId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shopName").value("Kiln Studio"))
				.andExpect(jsonPath("$.email").value("clay@example.test"));

		// Multi-field Product PATCH with missing owner commits NO changes
		mockMvc.perform(patch("/api/listings/{id}", productId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Should Not Persist",
								  "ownerId": 99999
								}
								"""))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/listings/{id}", productId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Glazed tea mug"))
				.andExpect(jsonPath("$.ownerId").value(sellerId));

		// Multi-field PATCH with valid shopName + invalid description commits NO changes
		mockMvc.perform(patch("/api/profiles/{id}", sellerId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "Should Not Save",
								  "description": "tiny"
								}
								"""))
				.andExpect(status().isBadRequest());

		mockMvc.perform(get("/api/profiles/{id}", sellerId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shopName").value("Kiln Studio"))
				.andExpect(jsonPath("$.description").value("Makes ceramic kitchenware"));

		// Empty tags array clears all tags on PATCH
		mockMvc.perform(patch("/api/profiles/{id}", sellerId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"tags\": []}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tags", hasSize(0)));

		mockMvc.perform(patch("/api/listings/{id}", productId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"tags\": [], \"ownerId\": " + otherSellerId + "}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.tags", hasSize(0)))
				.andExpect(jsonPath("$.ownerId").value(otherSellerId));
	}

	@Test
	void dtoValidationRulesEnforceExactBounds() throws Exception {
		long sellerId = createSeller("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", "ceramics");

		// Exact 11 tags fails
		List<String> elevenTags = new ArrayList<>();
		for (int i = 0; i < 11; i++) {
			elevenTags.add("tag" + i);
		}
		String elevenTagsJson = objectMapper.writeValueAsString(elevenTags);

		// Profile validation failures
		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": " a ",
								  "email": "not-an-email",
								  "description": " hi ",
								  "tags": %s
								}
								""".formatted(elevenTagsJson)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.shopName").exists())
				.andExpect(jsonPath("$.errors.email").exists())
				.andExpect(jsonPath("$.errors.description").exists())
				.andExpect(jsonPath("$.errors.tags").exists());

		// Overlength fields on profile (RFC-valid structure for 255-char email)
		String email255 = "a".repeat(64) + "@" + "b".repeat(61) + "." + "c".repeat(61) + "." + "d".repeat(62) + ".com";
		assertThat(email255).hasSize(255);
		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "%s",
								  "email": "%s",
								  "description": "%s",
								  "tags": ["%s"]
								}
								""".formatted(
								"s".repeat(101),
								email255,
								"d".repeat(1001),
								"t".repeat(41))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.shopName").exists())
				.andExpect(jsonPath("$.errors.email").exists())
				.andExpect(jsonPath("$.errors.description").exists())
				.andExpect(jsonPath("$.errors['tags[0]']").exists());

		// Blank and null tags rejected
		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "Valid Shop",
								  "email": "valid@example.test",
								  "description": "Valid description",
								  "tags": ["   "]
								}
								"""))
				.andExpect(status().isBadRequest());

		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "Valid Shop",
								  "email": "valid2@example.test",
								  "description": "Valid description",
								  "tags": [null]
								}
								"""))
				.andExpect(status().isBadRequest());

		// Product validation failures (missing, zero, negative ownerId, bounds)
		mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "x",
								  "description": "tiny",
								  "tags": [],
								  "ownerId": 0
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.name").exists())
				.andExpect(jsonPath("$.errors.description").exists())
				.andExpect(jsonPath("$.errors.ownerId").exists());

		mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Valid Mug",
								  "description": "Valid description",
								  "tags": ["mug"],
								  "ownerId": -5
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.ownerId").exists());

		mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Valid Mug",
								  "description": "Valid description",
								  "tags": ["mug"]
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.ownerId").exists());

		// Boundary valid values (exact max lengths and 10 tags)
		List<String> tenTags = new ArrayList<>();
		for (int i = 0; i < 10; i++) {
			tenTags.add("tag" + i);
		}
		mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "  %s  ",
								  "description": "  %s  ",
								  "tags": %s,
								  "ownerId": %d
								}
								""".formatted("n".repeat(100), "d".repeat(1000), objectMapper.writeValueAsString(tenTags), sellerId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.name").value("n".repeat(100)))
				.andExpect(jsonPath("$.tags", hasSize(10)));
	}

	@Test
	void paginationAcrossAllFiveEndpointsWorksAccurately() throws Exception {
		// Empty dataset checks
		mockMvc.perform(get("/api/profiles"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)))
				.andExpect(jsonPath("$.page").value(0))
				.andExpect(jsonPath("$.size").value(10))
				.andExpect(jsonPath("$.totalElements").value(0))
				.andExpect(jsonPath("$.totalPages").value(0))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true));

		mockMvc.perform(get("/api/listings"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(0))
				.andExpect(jsonPath("$.totalPages").value(0))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true));

		// Seed 5 sellers (all tagged ceramics) and 5 products under seller 1 (all tagged drinkware)
		List<Long> sellerIds = new ArrayList<>();
		for (int i = 1; i <= 5; i++) {
			sellerIds.add(createSeller("Studio " + i, "studio" + i + "@example.test", "Ceramic studio number " + i, "Ceramics", "ceramics"));
		}
		long emptyOwnerId = createSeller("Empty Studio", "empty@example.test", "No listings available yet", "wood");

		List<Long> productIds = new ArrayList<>();
		for (int i = 1; i <= 5; i++) {
			productIds.add(createProduct("Mug " + i, "Stoneware tea mug #" + i, sellerIds.get(0), "Drinkware", "drinkware"));
		}

		// Seller findAll page 0, 1, 2 (size=2 -> 3 pages)
		mockMvc.perform(get("/api/profiles").param("page", "0").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(6))
				.andExpect(jsonPath("$.totalPages").value(3))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(false))
				.andExpect(jsonPath("$.content[*].id", contains(sellerIds.get(0).intValue(), sellerIds.get(1).intValue())));

		// Out-of-range page returns 200 with empty content and accurate totals
		mockMvc.perform(get("/api/profiles").param("page", "9").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content", hasSize(0)))
				.andExpect(jsonPath("$.page").value(9))
				.andExpect(jsonPath("$.size").value(2))
				.andExpect(jsonPath("$.totalElements").value(6))
				.andExpect(jsonPath("$.totalPages").value(3));

		// Seller search distinct count across 3 pages
		mockMvc.perform(get("/api/profiles/search").param("tag", "CeRaMiCs").param("page", "2").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(5))
				.andExpect(jsonPath("$.totalPages").value(3))
				.andExpect(jsonPath("$.first").value(false))
				.andExpect(jsonPath("$.last").value(true))
				.andExpect(jsonPath("$.content[*].id", contains(sellerIds.get(4).intValue())));

		// Product findAll & search across 3 pages
		mockMvc.perform(get("/api/listings").param("page", "1").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(5))
				.andExpect(jsonPath("$.totalPages").value(3))
				.andExpect(jsonPath("$.first").value(false))
				.andExpect(jsonPath("$.last").value(false))
				.andExpect(jsonPath("$.content[*].id", contains(productIds.get(2).intValue(), productIds.get(3).intValue())));

		mockMvc.perform(get("/api/listings/search").param("tag", "DRINKWARE").param("page", "0").param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(5))
				.andExpect(jsonPath("$.totalPages").value(3))
				.andExpect(jsonPath("$.content[*].id", contains(productIds.get(0).intValue(), productIds.get(1).intValue())));

		// Substring tag returns empty page
		mockMvc.perform(get("/api/listings/search").param("tag", "drink"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(0))
				.andExpect(jsonPath("$.totalPages").value(0))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true))
				.andExpect(jsonPath("$.content", hasSize(0)));

		// findByOwnerId paginated across 3 pages
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", sellerIds.get(0))
						.param("page", "2")
						.param("size", "2"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(5))
				.andExpect(jsonPath("$.totalPages").value(3))
				.andExpect(jsonPath("$.last").value(true))
				.andExpect(jsonPath("$.content[*].id", contains(productIds.get(4).intValue())));

		// Existing owner with no products -> 200 OK with empty page
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", emptyOwnerId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(0))
				.andExpect(jsonPath("$.totalPages").value(0))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true))
				.andExpect(jsonPath("$.content", hasSize(0)));

		// Nonexistent owner -> 404 Not Found
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 99999))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.path").value("/api/listings/by-owner/99999"))
				.andExpect(jsonPath("$.errors").isEmpty());
	}

	@Test
	void endpointParameterValidationMalformedRequestsAndDuplicateEmailWorkCorrectly() throws Exception {
		long sellerId = createSeller("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", "ceramics");
		createSeller("Loom House", "loom@example.test", "Woven textiles studio", "textiles");

		// Zero and negative IDs -> 400 (not 404)
		mockMvc.perform(get("/api/profiles/0"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.id").exists());
		mockMvc.perform(get("/api/profiles/-1"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.id").exists());
		mockMvc.perform(get("/api/listings/0"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.id").exists());
		mockMvc.perform(get("/api/listings/by-owner/-2"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.ownerId").exists());

		// Non-numeric IDs -> 400
		mockMvc.perform(get("/api/profiles/abc"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.id").exists());
		mockMvc.perform(get("/api/listings/abc"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.id").exists());

		// Tag query param validation
		mockMvc.perform(get("/api/profiles/search"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.tag").exists());
		mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.tag").exists());
		mockMvc.perform(get("/api/listings/search").param("tag", "t".repeat(41)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.tag").exists());

		// Pagination parameter validation
		mockMvc.perform(get("/api/profiles").param("page", "-1"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.page").exists());
		mockMvc.perform(get("/api/profiles").param("size", "0"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.size").exists());
		mockMvc.perform(get("/api/listings").param("size", "101"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.size").exists());
		mockMvc.perform(get("/api/listings").param("page", "abc"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.page").exists());

		// Duplicate email (exact and case-insensitive) -> 409; retaining own email -> 200
		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "Dup Studio",
								  "email": "CLAY@EXAMPLE.TEST",
								  "description": "Duplicate email check",
								  "tags": ["art"]
								}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.path").value("/api/profiles"))
				.andExpect(jsonPath("$.errors").isEmpty());

		mockMvc.perform(patch("/api/profiles/{id}", sellerId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\": \"CLAY@example.test\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("clay@example.test"));

		// Malformed JSON, wrong value type, missing body -> 400
		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{not-valid-json"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400));

		mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Bad Owner Type",
								  "description": "Wrong type test",
								  "tags": ["mug"],
								  "ownerId": "not-a-number"
								}
								"""))
				.andExpect(status().isBadRequest());

		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON))
				.andExpect(status().isBadRequest());

		// Unsupported media type (415) and unsupported HTTP method (405)
		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.TEXT_PLAIN)
						.content("plain text"))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(jsonPath("$.status").value(415))
				.andExpect(jsonPath("$.errors").isEmpty());

		mockMvc.perform(delete("/api/profiles/{id}", sellerId))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.status").value(405))
				.andExpect(jsonPath("$.errors").isEmpty());

		// Missing seller/product -> 404
		mockMvc.perform(get("/api/profiles/99999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.path").value("/api/profiles/99999"));
		mockMvc.perform(get("/api/listings/99999"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.path").value("/api/listings/99999"));

		// Unknown route -> 404 ErrorResponse
		mockMvc.perform(get("/api/does-not-exist"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.path").value("/api/does-not-exist"))
				.andExpect(jsonPath("$.errors").isEmpty());
	}

	@Test
	void putValidationBoundariesAndDuplicateEmailAtomicityWorkCorrectly() throws Exception {
		long sellerA = createSeller("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", "ceramics");
		createSeller("Loom House", "loom@example.test", "Woven textiles studio", "textiles");
		long productId = createProduct("Tea Mug", "Blue stoneware mug", sellerA, "drinkware");

		// Invalid PUT on seller (missing/blank/short/invalid email/oversized tag)
		mockMvc.perform(put("/api/profiles/{id}", sellerA)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "   ",
								  "email": "bad-email",
								  "description": "1234",
								  "tags": ["%s"]
								}
								""".formatted("t".repeat(41))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.shopName").exists())
				.andExpect(jsonPath("$.errors.email").exists())
				.andExpect(jsonPath("$.errors.description").exists())
				.andExpect(jsonPath("$.errors['tags[0]']").exists());

		// Invalid PUT on product (null tags, invalid ownerId, blank name/description)
		mockMvc.perform(put("/api/listings/{id}", productId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": " ",
								  "description": " ",
								  "tags": null,
								  "ownerId": -1
								}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.name").exists())
				.andExpect(jsonPath("$.errors.description").exists())
				.andExpect(jsonPath("$.errors.tags").exists())
				.andExpect(jsonPath("$.errors.ownerId").exists());

		// Duplicate email on seller PUT -> 409 and existing record unchanged
		mockMvc.perform(put("/api/profiles/{id}", sellerA)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "Renamed Should Fail",
								  "email": "LOOM@EXAMPLE.TEST",
								  "description": "Should not overwrite sellerA",
								  "tags": ["other"]
								}
								"""))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409));

		mockMvc.perform(get("/api/profiles/{id}", sellerA))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shopName").value("Clay Studio"))
				.andExpect(jsonPath("$.email").value("clay@example.test"));

		// Invalid Product PATCH (multi-field with bad tag + valid name) leaves record unchanged
		mockMvc.perform(patch("/api/listings/{id}", productId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Should Not Change",
								  "tags": ["valid", "   "]
								}
								"""))
				.andExpect(status().isBadRequest());

		mockMvc.perform(get("/api/listings/{id}", productId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Tea Mug"))
				.andExpect(jsonPath("$.tags", contains("drinkware")));

		// Exact minimum valid lengths + RFC-valid exact 254-char email + exact 40-char tag
		String email254 = "a".repeat(64) + "@" + "b".repeat(61) + "." + "c".repeat(61) + "." + "d".repeat(61) + ".com";
		assertThat(email254).hasSize(254);
		String tag40 = "t".repeat(40);
		String tag1 = "z";

		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "  Ab  ",
								  "email": "  %s  ",
								  "description": "  12345  ",
								  "tags": ["  %s  ", "  %s  "]
								}
								""".formatted(email254, tag40, tag1)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.shopName").value("Ab"))
				.andExpect(jsonPath("$.email").value(email254))
				.andExpect(jsonPath("$.description").value("12345"))
				.andExpect(jsonPath("$.tags", contains(tag40, tag1)));

		// Search with padded 40-char tag succeeds (200 OK)
		mockMvc.perform(get("/api/profiles/search").param("tag", "  " + tag40 + "  "))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.totalElements").value(1))
				.andExpect(jsonPath("$.totalPages").value(1))
				.andExpect(jsonPath("$.first").value(true))
				.andExpect(jsonPath("$.last").value(true));

		// Product PATCH updating multiple valid fields together succeeds
		mockMvc.perform(patch("/api/listings/{id}", productId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "  Updated Mug  ",
								  "description": "  Updated stoneware description  ",
								  "tags": ["  glazed  ", "tea"]
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Updated Mug"))
				.andExpect(jsonPath("$.description").value("Updated stoneware description"))
				.andExpect(jsonPath("$.tags", contains("glazed", "tea")));

		// Seller PUT keeping own email with different capitalization succeeds
		mockMvc.perform(put("/api/profiles/{id}", sellerA)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "Clay Studio Renamed",
								  "email": "CLAY@EXAMPLE.TEST",
								  "description": "Updated studio description",
								  "tags": ["ceramics"]
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("clay@example.test"));
	}

	private long createSeller(String shopName, String email, String description, String... tags) throws Exception {
		String tagsJson = objectMapper.writeValueAsString(tags);
		MvcResult result = mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "%s",
								  "email": "%s",
								  "description": "%s",
								  "tags": %s
								}
								""".formatted(shopName, email, description, tagsJson)))
				.andExpect(status().isCreated())
				.andReturn();
		return readId(result);
	}

	private long createProduct(String name, String description, long ownerId, String... tags) throws Exception {
		String tagsJson = objectMapper.writeValueAsString(tags);
		MvcResult result = mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "%s",
								  "description": "%s",
								  "tags": %s,
								  "ownerId": %d
								}
								""".formatted(name, description, tagsJson, ownerId)))
				.andExpect(status().isCreated())
				.andReturn();
		return readId(result);
	}

	private long readId(MvcResult result) throws Exception {
		JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
		return root.get("id").asLong();
	}

}
