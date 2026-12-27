package edu.sst.independentmakersmarketplace.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.exception.ProductNotFoundException;
import edu.sst.independentmakersmarketplace.exception.SellerProfileNotFoundException;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

	@Mock
	private ProductRepository productRepository;

	@Mock
	private SellerProfileRepository sellerProfileRepository;

	@InjectMocks
	private ProductService productService;

	@Test
	void createThrowsSellerProfileNotFoundWhenOwnerMissing() {
		ProductCreateRequest request = new ProductCreateRequest(
				"Glazed tea mug",
				"Handmade blue stoneware mug",
				List.of("drinkware"),
				99L
		);
		when(sellerProfileRepository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> productService.create(request))
				.isInstanceOf(SellerProfileNotFoundException.class)
				.hasMessageContaining("99");

		verify(productRepository, never()).save(any(Product.class));
	}

	@Test
	void findByIdThrowsProductNotFoundWhenMissing() {
		when(productRepository.findById(42L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> productService.findById(42L))
				.isInstanceOf(ProductNotFoundException.class)
				.hasMessageContaining("42");
	}

	@Test
	void patchRejectsExplicitNullFieldsWithoutMutatingOrSaving() {
		ProductPatchRequest request = new ProductPatchRequest();
		request.setName(null);
		request.setDescription(null);
		request.setTags(null);
		request.setOwnerId(null);

		assertThatThrownBy(() -> productService.patch(1L, request))
				.isInstanceOf(InvalidRequestException.class)
				.satisfies(ex -> {
					InvalidRequestException ire = (InvalidRequestException) ex;
					assertThat(ire.getErrors()).containsKeys("name", "description", "tags", "ownerId");
				});

		verify(productRepository, never()).findById(any());
		verify(productRepository, never()).save(any(Product.class));
	}

	@Test
	void patchWithMissingNewOwnerThrowsWithoutSavingChanges() {
		SellerProfile originalOwner = new SellerProfile(
				"Clay Studio",
				"clay@example.test",
				"Makes ceramic kitchenware",
				List.of("ceramics")
		);
		Product existing = new Product(
				"Glazed tea mug",
				"Handmade blue stoneware mug",
				List.of("drinkware"),
				originalOwner
		);
		ProductPatchRequest request = new ProductPatchRequest();
		request.setName("Renamed Mug");
		request.setOwnerId(999L);

		when(productRepository.findById(5L)).thenReturn(Optional.of(existing));
		when(sellerProfileRepository.findById(999L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> productService.patch(5L, request))
				.isInstanceOf(SellerProfileNotFoundException.class)
				.hasMessageContaining("999");

		assertThat(existing.getName()).isEqualTo("Glazed tea mug");
		verify(productRepository, never()).save(any(Product.class));
	}

	@Test
	void findByOwnerIdThrowsSellerProfileNotFoundWithoutQueryingProducts() {
		when(sellerProfileRepository.findById(77L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> productService.findByOwnerId(77L, 0, 10))
				.isInstanceOf(SellerProfileNotFoundException.class)
				.hasMessageContaining("77");

		verify(productRepository, never()).findByOwner_Id(any(), any());
	}

	@Test
	void searchByTagAndPaginationRejectInvalidInputs() {
		assertThatThrownBy(() -> productService.searchByTag("   ", 0, 10))
				.isInstanceOf(InvalidRequestException.class)
				.satisfies(ex -> assertThat(((InvalidRequestException) ex).getErrors()).containsKey("tag"));

		assertThatThrownBy(() -> productService.searchByTag("t".repeat(41), 0, 10))
				.isInstanceOf(InvalidRequestException.class)
				.satisfies(ex -> assertThat(((InvalidRequestException) ex).getErrors()).containsKey("tag"));

		assertThatThrownBy(() -> productService.findAll(-1, 10))
				.isInstanceOf(InvalidRequestException.class)
				.satisfies(ex -> assertThat(((InvalidRequestException) ex).getErrors()).containsKey("page"));

		assertThatThrownBy(() -> productService.findAll(0, 101))
				.isInstanceOf(InvalidRequestException.class)
				.satisfies(ex -> assertThat(((InvalidRequestException) ex).getErrors()).containsKey("size"));

		verify(productRepository, never()).findDistinctByTag(any(), any());
		verify(productRepository, never()).findAll(any(org.springframework.data.domain.Pageable.class));
	}

}
