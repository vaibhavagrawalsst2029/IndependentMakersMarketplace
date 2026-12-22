package edu.sst.independentmakersmarketplace;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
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
	void requiredSampleWorkflowWorksEndToEnd() throws Exception {
		// 1. Create SellerProfile: Clay Studio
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

		// 2. Create Product: Glazed tea mug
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

		// 3. Find seller by ceramics tag
		mockMvc.perform(get("/api/profiles/search").param("tag", "ceramics"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id").value(sellerId))
				.andExpect(jsonPath("$[0].shopName").value("Clay Studio"));

		// 4. Find product by drinkware tag
		mockMvc.perform(get("/api/listings/search").param("tag", "drinkware"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id").value(productId))
				.andExpect(jsonPath("$[0].name").value("Glazed tea mug"));

		// 5. Retrieve product through owner ID and verify ownerId
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", sellerId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id").value(productId))
				.andExpect(jsonPath("$[0].ownerId").value(sellerId));
	}

	@Test
	void sellerProfileCrudAndSearchWorkCorrectly() throws Exception {
		// Create seller (with client-supplied id which must be ignored)
		MvcResult created = mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "id": 9999,
								  "shopName": "Clay Studio",
								  "email": "clay@example.test",
								  "description": "Makes ceramic kitchenware",
								  "tags": ["Ceramics", "ceramics", "homeware"]
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.tags", contains("Ceramics", "homeware")))
				.andReturn();

		long id = readId(created);
		assertThat(id).isNotEqualTo(9999L);

		// List all sellers
		mockMvc.perform(get("/api/profiles"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id").value(id));

		// Retrieve by ID
		mockMvc.perform(get("/api/profiles/{id}", id))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.shopName").value("Clay Studio"));

		// Replace (PUT) preserves original ID
		mockMvc.perform(put("/api/profiles/{id}", id)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "Kiln & Clay",
								  "email": "HELLO@kilnclay.test",
								  "description": "Wheel-thrown stoneware",
								  "tags": ["stoneware", "pottery"]
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.shopName").value("Kiln & Clay"))
				.andExpect(jsonPath("$.email").value("hello@kilnclay.test"))
				.andExpect(jsonPath("$.description").value("Wheel-thrown stoneware"))
				.andExpect(jsonPath("$.tags", contains("stoneware", "pottery")));

		// Patch only shopName; verify other fields remain unchanged
		mockMvc.perform(patch("/api/profiles/{id}", id)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "Kiln Studio"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.shopName").value("Kiln Studio"))
				.andExpect(jsonPath("$.email").value("hello@kilnclay.test"))
				.andExpect(jsonPath("$.description").value("Wheel-thrown stoneware"))
				.andExpect(jsonPath("$.tags", contains("stoneware", "pottery")));

		// Explicit null values in PATCH must NOT overwrite existing values
		mockMvc.perform(patch("/api/profiles/{id}", id)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": null,
								  "email": null,
								  "description": null,
								  "tags": null
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(id))
				.andExpect(jsonPath("$.shopName").value("Kiln Studio"))
				.andExpect(jsonPath("$.email").value("hello@kilnclay.test"))
				.andExpect(jsonPath("$.description").value("Wheel-thrown stoneware"))
				.andExpect(jsonPath("$.tags", contains("stoneware", "pottery")));

		// Search mixed-case tag
		mockMvc.perform(get("/api/profiles/search").param("tag", "StOnEwArE"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id").value(id));

		// Partial tag substring must not match
		mockMvc.perform(get("/api/profiles/search").param("tag", "stone"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));

		// Nonexistent tag returns empty list
		mockMvc.perform(get("/api/profiles/search").param("tag", "glassblowing"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void productCrudSearchAndOwnerValidationWorkCorrectly() throws Exception {
		long ownerA = createSeller("Clay Studio", "clay@example.test", "Ceramics", "ceramics");
		long ownerB = createSeller("Oak Workshop", "oak@example.test", "Woodcraft", "wood");

		// Create products
		long mugId = createProduct("Glazed tea mug", "Blue stoneware mug", ownerA, "drinkware", "mug");
		long bowlId = createProduct("Oak salad bowl", "Hand-turned bowl", ownerB, "tableware");

		// List all products
		mockMvc.perform(get("/api/listings"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[*].id", containsInAnyOrder((int) mugId, (int) bowlId)));

		// Get by ID
		mockMvc.perform(get("/api/listings/{id}", mugId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Glazed tea mug"))
				.andExpect(jsonPath("$.ownerId").value(ownerA));

		// Replace (PUT) including changing owner to ownerB
		mockMvc.perform(put("/api/listings/{id}", mugId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Speckled tea mug",
								  "description": "Updated matte glaze mug",
								  "tags": ["drinkware", "gift"],
								  "ownerId": %d
								}
								""".formatted(ownerB)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(mugId))
				.andExpect(jsonPath("$.name").value("Speckled tea mug"))
				.andExpect(jsonPath("$.description").value("Updated matte glaze mug"))
				.andExpect(jsonPath("$.tags", contains("drinkware", "gift")))
				.andExpect(jsonPath("$.ownerId").value(ownerB));

		// Patch only description; verify other fields remain unchanged
		mockMvc.perform(patch("/api/listings/{id}", mugId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "description": "Limited-edition matte glaze mug"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(mugId))
				.andExpect(jsonPath("$.name").value("Speckled tea mug"))
				.andExpect(jsonPath("$.description").value("Limited-edition matte glaze mug"))
				.andExpect(jsonPath("$.tags", contains("drinkware", "gift")))
				.andExpect(jsonPath("$.ownerId").value(ownerB));

		// Explicit null values in PATCH must NOT overwrite existing values
		mockMvc.perform(patch("/api/listings/{id}", mugId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": null,
								  "description": null,
								  "tags": null,
								  "ownerId": null
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Speckled tea mug"))
				.andExpect(jsonPath("$.description").value("Limited-edition matte glaze mug"))
				.andExpect(jsonPath("$.tags", contains("drinkware", "gift")))
				.andExpect(jsonPath("$.ownerId").value(ownerB));

		// Search products case-insensitively
		mockMvc.perform(get("/api/listings/search").param("tag", "DrInKwArE"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id").value(mugId));

		// Find products by ownerB returns both products now
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerB))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)));

		// OwnerA now has no products
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerA))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));

		// Nonexistent owner on POST/PUT/PATCH -> 404
		mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Orphan mug",
								  "description": "No valid owner",
								  "tags": ["drinkware"],
								  "ownerId": 99999
								}
								"""))
				.andExpect(status().isNotFound());

		mockMvc.perform(put("/api/listings/{id}", mugId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Speckled tea mug",
								  "description": "Updated",
								  "tags": ["drinkware"],
								  "ownerId": 99999
								}
								"""))
				.andExpect(status().isNotFound());

		mockMvc.perform(patch("/api/listings/{id}", mugId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "ownerId": 99999
								}
								"""))
				.andExpect(status().isNotFound());
	}

	@Test
	void findByOwnerIdReturnsEmptyListWhenOwnerExistsWithNoProducts() throws Exception {
		long ownerId = createSeller("Empty Studio", "empty@example.test", "No listings yet", "pottery");

		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(0)));
	}

	@Test
	void findByOwnerIdReturnsNotFoundWhenOwnerDoesNotExist() throws Exception {
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 99999))
				.andExpect(status().isNotFound());
	}

	@Test
	void validationAndErrorStatusCodesWorkCorrectly() throws Exception {
		long sellerId = createSeller("Clay Studio", "clay@example.test", "Ceramics", "ceramics");
		long secondSellerId = createSeller("Loom House", "loom@example.test", "Textiles", "textiles");

		// Invalid email -> 400
		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "Bad Email Shop",
								  "email": "not-an-email",
								  "description": "Desc",
								  "tags": ["art"]
								}
								"""))
				.andExpect(status().isBadRequest());

		// Missing required fields -> 400
		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": ""
								}
								"""))
				.andExpect(status().isBadRequest());

		mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Incomplete product"
								}
								"""))
				.andExpect(status().isBadRequest());

		// Empty tags list and blank tag entry -> 400
		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "No Tags Shop",
								  "email": "notags@example.test",
								  "description": "Desc",
								  "tags": []
								}
								"""))
				.andExpect(status().isBadRequest());

		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "Blank Tag Shop",
								  "email": "blanktag@example.test",
								  "description": "Desc",
								  "tags": ["   "]
								}
								"""))
				.andExpect(status().isBadRequest());

		// Blank search query -> 400
		mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
				.andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/listings/search").param("tag", "   "))
				.andExpect(status().isBadRequest());

		// Duplicate email (exact and case-insensitive) -> 409
		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "Duplicate Shop",
								  "email": "clay@example.test",
								  "description": "Desc",
								  "tags": ["art"]
								}
								"""))
				.andExpect(status().isConflict());

		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "Mixed Case Dup",
								  "email": "CLAY@EXAMPLE.TEST",
								  "description": "Desc",
								  "tags": ["art"]
								}
								"""))
				.andExpect(status().isConflict());

		// Updating second seller to first seller's email (different case) -> 409
		mockMvc.perform(patch("/api/profiles/{id}", secondSellerId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "email": "CLAY@example.test"
								}
								"""))
				.andExpect(status().isConflict());

		// Updating seller while keeping its own email (different case) -> 200
		mockMvc.perform(patch("/api/profiles/{id}", sellerId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "email": "CLAY@example.test"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("clay@example.test"));

		// Invalid non-null values in PATCH -> 400
		mockMvc.perform(patch("/api/profiles/{id}", sellerId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "   "
								}
								"""))
				.andExpect(status().isBadRequest());

		mockMvc.perform(patch("/api/profiles/{id}", sellerId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "email": "bad-email"
								}
								"""))
				.andExpect(status().isBadRequest());

		mockMvc.perform(patch("/api/profiles/{id}", sellerId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "tags": []
								}
								"""))
				.andExpect(status().isBadRequest());

		// Missing seller ID -> 404
		mockMvc.perform(get("/api/profiles/{id}", 99999))
				.andExpect(status().isNotFound());
		mockMvc.perform(put("/api/profiles/{id}", 99999)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "Ghost",
								  "email": "ghost@example.test",
								  "description": "Missing",
								  "tags": ["none"]
								}
								"""))
				.andExpect(status().isNotFound());
		mockMvc.perform(patch("/api/profiles/{id}", 99999)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "shopName": "Ghost"
								}
								"""))
				.andExpect(status().isNotFound());

		// Missing product ID -> 404
		mockMvc.perform(get("/api/listings/{id}", 99999))
				.andExpect(status().isNotFound());
		mockMvc.perform(put("/api/listings/{id}", 99999)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Ghost mug",
								  "description": "Missing",
								  "tags": ["none"],
								  "ownerId": %d
								}
								""".formatted(sellerId)))
				.andExpect(status().isNotFound());
		mockMvc.perform(patch("/api/listings/{id}", 99999)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "description": "Ghost"
								}
								"""))
				.andExpect(status().isNotFound());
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
