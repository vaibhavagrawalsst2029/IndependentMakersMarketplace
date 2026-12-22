package edu.sst.independentmakersmarketplace.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class MarketplaceRepositoryTests {

	@Autowired
	private SellerProfileRepository sellerProfileRepository;

	@Autowired
	private ProductRepository productRepository;

	@Test
	void findByEmailIgnoreCaseMatchesRegardlessOfCase() {
		SellerProfile saved = sellerProfileRepository.saveAndFlush(
				new SellerProfile("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", List.of("ceramics"))
		);

		Optional<SellerProfile> found = sellerProfileRepository.findByEmailIgnoreCase("CLAY@Example.TEST");

		assertThat(found).isPresent();
		assertThat(found.get().getId()).isEqualTo(saved.getId());
	}

	@Test
	void sellerProfileUniqueEmailConstraintIsEnforced() {
		sellerProfileRepository.saveAndFlush(
				new SellerProfile("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", List.of("ceramics"))
		);

		SellerProfile duplicate = new SellerProfile(
				"Second Studio",
				"clay@example.test",
				"Another ceramics shop",
				List.of("pottery")
		);

		assertThatThrownBy(() -> sellerProfileRepository.saveAndFlush(duplicate))
				.isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void sellerProfileFindDistinctByTagMatchesWholeTagCaseInsensitivelyWithoutDuplicates() {
		SellerProfile seller = sellerProfileRepository.saveAndFlush(
				new SellerProfile(
						"Clay Studio",
						"clay@example.test",
						"Makes ceramic kitchenware",
						List.of("Ceramics", "ceramics", "homeware")
				)
		);

		assertThat(sellerProfileRepository.findDistinctByTag("cErAmIcS"))
				.extracting(SellerProfile::getId)
				.containsExactly(seller.getId());

		// Substring must not match.
		assertThat(sellerProfileRepository.findDistinctByTag("ceramic")).isEmpty();
		assertThat(sellerProfileRepository.findDistinctByTag("woodwork")).isEmpty();
	}

	@Test
	void productFindDistinctByTagAndFindByOwnerIdWorkCorrectly() {
		SellerProfile sellerA = sellerProfileRepository.saveAndFlush(
				new SellerProfile("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", List.of("ceramics"))
		);
		SellerProfile sellerB = sellerProfileRepository.saveAndFlush(
				new SellerProfile("Loom House", "loom@example.test", "Woven goods", List.of("textiles"))
		);

		Product mug = productRepository.saveAndFlush(
				new Product("Glazed tea mug", "Handmade blue stoneware mug", List.of("Drinkware", "drinkware"), sellerA)
		);
		Product bowl = productRepository.saveAndFlush(
				new Product("Serving bowl", "Large speckled bowl", List.of("kitchenware"), sellerA)
		);
		productRepository.saveAndFlush(
				new Product("Linen scarf", "Soft summer scarf", List.of("apparel"), sellerB)
		);

		assertThat(productRepository.findDistinctByTag("DRINKWARE"))
				.extracting(Product::getId)
				.containsExactly(mug.getId());

		assertThat(productRepository.findDistinctByTag("drink")).isEmpty();

		assertThat(productRepository.findByOwner_Id(sellerA.getId()))
				.extracting(Product::getId)
				.containsExactlyInAnyOrder(mug.getId(), bowl.getId());
	}

}
