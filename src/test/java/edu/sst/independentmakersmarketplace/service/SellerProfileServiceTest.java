package edu.sst.independentmakersmarketplace.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.DuplicateEmailException;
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
		SQLException uniqueViolation = new SQLException("duplicate key value violates unique constraint", "23505");
		when(sellerProfileRepository.saveAndFlush(any(SellerProfile.class)))
				.thenThrow(new DataIntegrityViolationException("constraint violation", uniqueViolation));

		assertThatThrownBy(() -> sellerProfileService.create(request))
				.isInstanceOf(DuplicateEmailException.class)
				.hasMessageContaining("clay@example.test");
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

}
