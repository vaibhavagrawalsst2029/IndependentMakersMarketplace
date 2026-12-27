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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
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
	void sellerProfileFindDistinctByTagPaginatesDistinctMatchesAccurately() {
		SellerProfile s1 = sellerProfileRepository.saveAndFlush(
				new SellerProfile("Clay One", "one@example.test", "Handmade stoneware", List.of("Ceramics", "ceramics"))
		);
		SellerProfile s2 = sellerProfileRepository.saveAndFlush(
				new SellerProfile("Clay Two", "two@example.test", "Wheel thrown mugs", List.of("ceramics", "CERAMICS"))
		);
		SellerProfile s3 = sellerProfileRepository.saveAndFlush(
				new SellerProfile("Clay Three", "three@example.test", "Porcelain bowls", List.of("Ceramics"))
		);
		SellerProfile s4 = sellerProfileRepository.saveAndFlush(
				new SellerProfile("Clay Four", "four@example.test", "Ceramic plates", List.of("ceramics"))
		);
		SellerProfile s5 = sellerProfileRepository.saveAndFlush(
				new SellerProfile("Clay Five", "five@example.test", "Glazed vases", List.of("CERAMICS"))
		);
		sellerProfileRepository.saveAndFlush(
				new SellerProfile("Loom Shop", "loom@example.test", "Woven textiles shop", List.of("textiles"))
		);

		Pageable page0 = PageRequest.of(0, 2, Sort.by(Sort.Direction.ASC, "id"));
		Pageable page1 = PageRequest.of(1, 2, Sort.by(Sort.Direction.ASC, "id"));
		Pageable page2 = PageRequest.of(2, 2, Sort.by(Sort.Direction.ASC, "id"));
		Pageable outOfRange = PageRequest.of(5, 2, Sort.by(Sort.Direction.ASC, "id"));

		Page<SellerProfile> p0 = sellerProfileRepository.findDistinctByTag("cErAmIcS", page0);
		Page<SellerProfile> p1 = sellerProfileRepository.findDistinctByTag("cErAmIcS", page1);
		Page<SellerProfile> p2 = sellerProfileRepository.findDistinctByTag("cErAmIcS", page2);
		Page<SellerProfile> pOut = sellerProfileRepository.findDistinctByTag("cErAmIcS", outOfRange);

		assertThat(p0.getTotalElements()).isEqualTo(5L);
		assertThat(p0.getTotalPages()).isEqualTo(3);
		assertThat(p0.isFirst()).isTrue();
		assertThat(p0.isLast()).isFalse();
		assertThat(p0.getContent()).extracting(SellerProfile::getId).containsExactly(s1.getId(), s2.getId());

		assertThat(p1.getContent()).extracting(SellerProfile::getId).containsExactly(s3.getId(), s4.getId());
		assertThat(p1.isFirst()).isFalse();
		assertThat(p1.isLast()).isFalse();

		assertThat(p2.getContent()).extracting(SellerProfile::getId).containsExactly(s5.getId());
		assertThat(p2.isFirst()).isFalse();
		assertThat(p2.isLast()).isTrue();

		assertThat(pOut.getContent()).isEmpty();
		assertThat(pOut.getTotalElements()).isEqualTo(5L);

		// Substring must not match.
		assertThat(sellerProfileRepository.findDistinctByTag("ceramic", page0).getTotalElements()).isZero();
		assertThat(sellerProfileRepository.findDistinctByTag("woodwork", page0).getContent()).isEmpty();
	}

	@Test
	void productFindDistinctByTagAndFindByOwnerIdPaginateAccurately() {
		SellerProfile sellerA = sellerProfileRepository.saveAndFlush(
				new SellerProfile("Clay Studio", "clay@example.test", "Makes ceramic kitchenware", List.of("ceramics"))
		);
		SellerProfile sellerB = sellerProfileRepository.saveAndFlush(
				new SellerProfile("Loom House", "loom@example.test", "Woven goods studio", List.of("textiles"))
		);

		Product p1 = productRepository.saveAndFlush(
				new Product("Mug One", "Blue stoneware mug", List.of("Drinkware", "drinkware"), sellerA)
		);
		Product p2 = productRepository.saveAndFlush(
				new Product("Mug Two", "Green stoneware mug", List.of("DRINKWARE", "drinkware"), sellerA)
		);
		Product p3 = productRepository.saveAndFlush(
				new Product("Cup Three", "White porcelain cup", List.of("drinkware"), sellerA)
		);
		productRepository.saveAndFlush(
				new Product("Linen scarf", "Soft summer scarf", List.of("apparel"), sellerB)
		);

		Pageable page0 = PageRequest.of(0, 2, Sort.by(Sort.Direction.ASC, "id"));
		Pageable page1 = PageRequest.of(1, 2, Sort.by(Sort.Direction.ASC, "id"));

		Page<Product> tagPage0 = productRepository.findDistinctByTag("DRINKWARE", page0);
		Page<Product> tagPage1 = productRepository.findDistinctByTag("DRINKWARE", page1);

		assertThat(tagPage0.getTotalElements()).isEqualTo(3L);
		assertThat(tagPage0.getTotalPages()).isEqualTo(2);
		assertThat(tagPage0.getContent()).extracting(Product::getId).containsExactly(p1.getId(), p2.getId());
		assertThat(tagPage1.getContent()).extracting(Product::getId).containsExactly(p3.getId());

		assertThat(productRepository.findDistinctByTag("drink", page0).getTotalElements()).isZero();

		Page<Product> ownerPage0 = productRepository.findByOwner_Id(sellerA.getId(), page0);
		Page<Product> ownerPage1 = productRepository.findByOwner_Id(sellerA.getId(), page1);
		assertThat(ownerPage0.getTotalElements()).isEqualTo(3L);
		assertThat(ownerPage0.getContent()).extracting(Product::getId).containsExactly(p1.getId(), p2.getId());
		assertThat(ownerPage1.getContent()).extracting(Product::getId).containsExactly(p3.getId());
	}

}
