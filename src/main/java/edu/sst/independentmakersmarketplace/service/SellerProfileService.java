package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.DuplicateEmailException;
import edu.sst.independentmakersmarketplace.exception.ResourceNotFoundException;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SellerProfileService {

	private static final String EMAIL_UNIQUE_CONSTRAINT = "uk_seller_profiles_email";

	private final SellerProfileRepository sellerProfileRepository;

	public SellerProfileService(SellerProfileRepository sellerProfileRepository) {
		this.sellerProfileRepository = sellerProfileRepository;
	}

	@Transactional
	public SellerProfileResponse create(SellerProfileCreateRequest request) {
		String normalizedEmail = normalizeEmail(request.getEmail());
		if (sellerProfileRepository.findByEmailIgnoreCase(normalizedEmail).isPresent()) {
			throw new DuplicateEmailException("A seller profile with email '" + normalizedEmail + "' already exists");
		}

		SellerProfile profile = new SellerProfile(
				request.getShopName().trim(),
				normalizedEmail,
				request.getDescription().trim(),
				normalizeTags(request.getTags())
		);
		return toResponse(saveAndFlushHandlingDuplicateEmail(profile, normalizedEmail));
	}

	@Transactional(readOnly = true)
	public List<SellerProfileResponse> findAll() {
		return sellerProfileRepository.findAll().stream()
				.map(this::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public SellerProfileResponse findById(Long id) {
		SellerProfile profile = sellerProfileRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Seller profile not found with id: " + id));
		return toResponse(profile);
	}

	@Transactional
	public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
		SellerProfile existing = sellerProfileRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Seller profile not found with id: " + id));

		String normalizedEmail = normalizeEmail(request.getEmail());
		ensureEmailAvailableForUpdate(id, normalizedEmail);

		existing.setShopName(request.getShopName().trim());
		existing.setEmail(normalizedEmail);
		existing.setDescription(request.getDescription().trim());
		existing.setTags(normalizeTags(request.getTags()));

		return toResponse(saveAndFlushHandlingDuplicateEmail(existing, normalizedEmail));
	}

	/**
	 * Partially updates a seller profile.
	 * Fields that are omitted or explicitly set to {@code null} keep their current values.
	 */
	@Transactional
	public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
		SellerProfile existing = sellerProfileRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Seller profile not found with id: " + id));

		if (request.getShopName() != null) {
			existing.setShopName(request.getShopName().trim());
		}

		String emailForError = existing.getEmail();
		if (request.getEmail() != null) {
			String normalizedEmail = normalizeEmail(request.getEmail());
			ensureEmailAvailableForUpdate(id, normalizedEmail);
			existing.setEmail(normalizedEmail);
			emailForError = normalizedEmail;
		}

		if (request.getDescription() != null) {
			existing.setDescription(request.getDescription().trim());
		}

		if (request.getTags() != null) {
			existing.setTags(normalizeTags(request.getTags()));
		}

		return toResponse(saveAndFlushHandlingDuplicateEmail(existing, emailForError));
	}

	@Transactional(readOnly = true)
	public List<SellerProfileResponse> searchByTag(String tag) {
		if (tag == null || tag.trim().isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag query parameter must not be blank");
		}
		return sellerProfileRepository.findDistinctByTag(tag.trim()).stream()
				.map(this::toResponse)
				.toList();
	}

	private void ensureEmailAvailableForUpdate(Long currentId, String normalizedEmail) {
		sellerProfileRepository.findByEmailIgnoreCase(normalizedEmail)
				.filter(other -> !other.getId().equals(currentId))
				.ifPresent(other -> {
					throw new DuplicateEmailException(
							"A seller profile with email '" + normalizedEmail + "' already exists"
					);
				});
	}

	private SellerProfile saveAndFlushHandlingDuplicateEmail(SellerProfile profile, String normalizedEmail) {
		try {
			return sellerProfileRepository.saveAndFlush(profile);
		} catch (DataIntegrityViolationException ex) {
			if (isEmailUniqueConstraintViolation(ex)) {
				throw new DuplicateEmailException(
						"A seller profile with email '" + normalizedEmail + "' already exists",
						ex
				);
			}
			throw ex;
		}
	}

	private boolean isEmailUniqueConstraintViolation(DataIntegrityViolationException ex) {
		Throwable current = ex;
		while (current != null) {
			if (current instanceof SQLException sqlException && "23505".equals(sqlException.getSQLState())) {
				return true;
			}
			String message = current.getMessage();
			if (message != null && message.toLowerCase(Locale.ROOT).contains(EMAIL_UNIQUE_CONSTRAINT)) {
				return true;
			}
			current = current.getCause();
		}
		return false;
	}

	private String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private List<String> normalizeTags(List<String> tags) {
		Map<String, String> uniqueTags = new LinkedHashMap<>();
		for (String tag : tags) {
			String trimmed = tag.trim();
			uniqueTags.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
		}
		return new ArrayList<>(uniqueTags.values());
	}

	private SellerProfileResponse toResponse(SellerProfile profile) {
		return new SellerProfileResponse(
				profile.getId(),
				profile.getShopName(),
				profile.getEmail(),
				profile.getDescription(),
				profile.getTags()
		);
	}

}
