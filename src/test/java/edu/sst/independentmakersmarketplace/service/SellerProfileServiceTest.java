package edu.sst.independentmakersmarketplace.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.DuplicateSellerProfileEmailException;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class SellerProfileServiceTest {

	@Mock
	private SellerProfileRepository sellerProfileRepository;

	@InjectMocks
	private SellerProfileService sellerProfileService;

	@Test
	void createTranslatesUniqueEmailDataIntegrityViolationToDuplicateEmailException() {
		SellerProfileCreateRequest request = new SellerProfileCreateRequest(
				"Clay Studio",
				"Clay@Example.Test",
				"Makes ceramic kitchenware",
				List.of("ceramics")
		);

		when(sellerProfileRepository.findByEmailIgnoreCase("clay@example.test")).thenReturn(Optional.empty());
		SQLException uniqueViolation = new SQLException(
				"duplicate key value violates unique constraint \"uk_seller_profiles_email\"",
				"23505"
		);
		when(sellerProfileRepository.saveAndFlush(any(SellerProfile.class)))
				.thenThrow(new DataIntegrityViolationException("constraint violation", uniqueViolation));

		assertThatThrownBy(() -> sellerProfileService.create(request))
				.isInstanceOf(DuplicateSellerProfileEmailException.class)
				.hasMessageContaining("clay@example.test");
	}

	@Test
	void createRethrowsUnrelatedUniqueConstraintViolation() {
		SellerProfileCreateRequest request = new SellerProfileCreateRequest(
				"Clay Studio",
				"clay@example.test",
				"Makes ceramic kitchenware",
				List.of("ceramics")
		);

		when(sellerProfileRepository.findByEmailIgnoreCase("clay@example.test")).thenReturn(Optional.empty());
		DataIntegrityViolationException unrelatedUnique = new DataIntegrityViolationException(
				"other unique constraint",
				new SQLException("duplicate key value violates unique constraint \"uk_other_field\"", "23505")
		);
		when(sellerProfileRepository.saveAndFlush(any(SellerProfile.class))).thenThrow(unrelatedUnique);

		assertThatThrownBy(() -> sellerProfileService.create(request))
				.isSameAs(unrelatedUnique);
	}

	@Test
	void createRethrowsUnrelatedDataIntegrityViolation() {
		SellerProfileCreateRequest request = new SellerProfileCreateRequest(
				"Clay Studio",
				"clay@example.test",
				"Makes ceramic kitchenware",
				List.of("ceramics")
		);

		when(sellerProfileRepository.findByEmailIgnoreCase("clay@example.test")).thenReturn(Optional.empty());
		DataIntegrityViolationException unrelated = new DataIntegrityViolationException(
				"other constraint",
				new SQLException("not null violation", "23502")
		);
		when(sellerProfileRepository.saveAndFlush(any(SellerProfile.class))).thenThrow(unrelated);

		assertThatThrownBy(() -> sellerProfileService.create(request))
				.isSameAs(unrelated);
	}

	@Test
	void patchRejectsExplicitNullFields() {
		SellerProfilePatchRequest request = new SellerProfilePatchRequest();
		request.setShopName(null);
		request.setTags(null);

		assertThatThrownBy(() -> sellerProfileService.patch(1L, request))
				.isInstanceOf(InvalidRequestException.class)
				.satisfies(ex -> {
					InvalidRequestException ire = (InvalidRequestException) ex;
					assertThat(ire.getErrors()).containsKeys("shopName", "tags");
				});
	}

	@Test
	void searchByTagRejectsBlankAndOversizedTags() {
		assertThatThrownBy(() -> sellerProfileService.searchByTag("   ", 0, 10))
				.isInstanceOf(InvalidRequestException.class)
				.satisfies(ex -> assertThat(((InvalidRequestException) ex).getErrors()).containsKey("tag"));

		assertThatThrownBy(() -> sellerProfileService.searchByTag("a".repeat(41), 0, 10))
				.isInstanceOf(InvalidRequestException.class)
				.satisfies(ex -> assertThat(((InvalidRequestException) ex).getErrors()).containsKey("tag"));
	}

}
