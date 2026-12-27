package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePageResponse;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.DuplicateSellerProfileEmailException;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.exception.SellerProfileNotFoundException;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SellerProfileService {

	private static final String EMAIL_UNIQUE_CONSTRAINT = "uk_seller_profiles_email";
	private static final int MAX_PAGE_SIZE = 100;
	private static final int MAX_TAG_LENGTH = 40;

	private final SellerProfileRepository sellerProfileRepository;

	public SellerProfileService(SellerProfileRepository sellerProfileRepository) {
		this.sellerProfileRepository = sellerProfileRepository;
	}

	@Transactional
	public SellerProfileResponse create(SellerProfileCreateRequest request) {
		String normalizedEmail = normalizeEmail(request.getEmail());
		if (sellerProfileRepository.findByEmailIgnoreCase(normalizedEmail).isPresent()) {
			throw new DuplicateSellerProfileEmailException(
					"A seller profile with email '" + normalizedEmail + "' already exists"
			);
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
	public SellerProfilePageResponse findAll(int page, int size) {
		Pageable pageable = buildPageable(page, size);
		return toPageResponse(sellerProfileRepository.findAll(pageable));
	}

	@Transactional(readOnly = true)
	public SellerProfileResponse findById(Long id) {
		SellerProfile profile = sellerProfileRepository.findById(id)
				.orElseThrow(() -> new SellerProfileNotFoundException("Seller profile not found with id: " + id));
		return toResponse(profile);
	}

	@Transactional
	public SellerProfileResponse replace(Long id, SellerProfileReplaceRequest request) {
		SellerProfile existing = sellerProfileRepository.findById(id)
				.orElseThrow(() -> new SellerProfileNotFoundException("Seller profile not found with id: " + id));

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
	 * Omitted fields are preserved; explicit {@code null} values are rejected with HTTP 400.
	 * Validation and conflict checks run before mutating the entity.
	 */
	@Transactional
	public SellerProfileResponse patch(Long id, SellerProfilePatchRequest request) {
		validatePatchRequest(request);

		SellerProfile existing = sellerProfileRepository.findById(id)
				.orElseThrow(() -> new SellerProfileNotFoundException("Seller profile not found with id: " + id));

		String normalizedEmail = null;
		if (request.isEmailPresent()) {
			normalizedEmail = normalizeEmail(request.getEmail());
			ensureEmailAvailableForUpdate(id, normalizedEmail);
		}

		if (request.isShopNamePresent()) {
			existing.setShopName(request.getShopName().trim());
		}

		if (request.isEmailPresent()) {
			existing.setEmail(normalizedEmail);
		}

		if (request.isDescriptionPresent()) {
			existing.setDescription(request.getDescription().trim());
		}

		if (request.isTagsPresent()) {
			existing.setTags(normalizeTags(request.getTags()));
		}

		String emailForError = normalizedEmail != null ? normalizedEmail : existing.getEmail();
		return toResponse(saveAndFlushHandlingDuplicateEmail(existing, emailForError));
	}

	@Transactional(readOnly = true)
	public SellerProfilePageResponse searchByTag(String tag, int page, int size) {
		String normalizedTag = normalizeSearchTag(tag);
		Pageable pageable = buildPageable(page, size);
		return toPageResponse(sellerProfileRepository.findDistinctByTag(normalizedTag, pageable));
	}

	private void validatePatchRequest(SellerProfilePatchRequest request) {
		Map<String, String> errors = new LinkedHashMap<>();
		if (request.isShopNamePresent() && request.getShopName() == null) {
			errors.put("shopName", "must not be null");
		}
		if (request.isEmailPresent() && request.getEmail() == null) {
			errors.put("email", "must not be null");
		}
		if (request.isDescriptionPresent() && request.getDescription() == null) {
			errors.put("description", "must not be null");
		}
		if (request.isTagsPresent() && request.getTags() == null) {
			errors.put("tags", "must not be null");
		}
		if (!errors.isEmpty()) {
			throw new InvalidRequestException("Validation failed", errors);
		}
	}

	private Pageable buildPageable(int page, int size) {
		Map<String, String> errors = new LinkedHashMap<>();
		if (page < 0) {
			errors.put("page", "must be greater than or equal to 0");
		}
		if (size < 1 || size > MAX_PAGE_SIZE) {
			errors.put("size", "must be between 1 and " + MAX_PAGE_SIZE);
		}
		if (!errors.isEmpty()) {
			throw new InvalidRequestException("Validation failed", errors);
		}
		return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
	}

	private String normalizeSearchTag(String tag) {
		if (tag == null || tag.trim().isEmpty()) {
			throw new InvalidRequestException("Validation failed", Map.of("tag", "must not be blank"));
		}
		String trimmed = tag.trim();
		if (trimmed.length() > MAX_TAG_LENGTH) {
			throw new InvalidRequestException(
					"Validation failed",
					Map.of("tag", "must be between 1 and " + MAX_TAG_LENGTH + " characters")
			);
		}
		return trimmed;
	}

	private void ensureEmailAvailableForUpdate(Long currentId, String normalizedEmail) {
		sellerProfileRepository.findByEmailIgnoreCase(normalizedEmail)
				.filter(other -> !other.getId().equals(currentId))
				.ifPresent(other -> {
					throw new DuplicateSellerProfileEmailException(
							"A seller profile with email '" + normalizedEmail + "' already exists"
					);
				});
	}

	private SellerProfile saveAndFlushHandlingDuplicateEmail(SellerProfile profile, String normalizedEmail) {
		try {
			return sellerProfileRepository.saveAndFlush(profile);
		} catch (DataIntegrityViolationException ex) {
			if (isEmailUniqueConstraintViolation(ex)) {
				throw new DuplicateSellerProfileEmailException(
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
			String message = current.getMessage();
			String lowerMessage = message == null ? "" : message.toLowerCase(Locale.ROOT);
			if (lowerMessage.contains(EMAIL_UNIQUE_CONSTRAINT)) {
				return true;
			}
			if (current instanceof SQLException sqlException
					&& "23505".equals(sqlException.getSQLState())
					&& lowerMessage.contains("email")) {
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

	private SellerProfilePageResponse toPageResponse(Page<SellerProfile> resultPage) {
		List<SellerProfileResponse> content = resultPage.getContent().stream()
				.map(this::toResponse)
				.toList();
		return new SellerProfilePageResponse(
				content,
				resultPage.getNumber(),
				resultPage.getSize(),
				resultPage.getTotalElements(),
				resultPage.getTotalPages(),
				resultPage.isFirst(),
				resultPage.isLast()
		);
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
