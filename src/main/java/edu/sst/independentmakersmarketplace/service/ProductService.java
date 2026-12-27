package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPageResponse;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import edu.sst.independentmakersmarketplace.exception.ProductNotFoundException;
import edu.sst.independentmakersmarketplace.exception.SellerProfileNotFoundException;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

	private static final int MAX_PAGE_SIZE = 100;
	private static final int MAX_TAG_LENGTH = 40;

	private final ProductRepository productRepository;
	private final SellerProfileRepository sellerProfileRepository;

	public ProductService(ProductRepository productRepository, SellerProfileRepository sellerProfileRepository) {
		this.productRepository = productRepository;
		this.sellerProfileRepository = sellerProfileRepository;
	}

	@Transactional
	public ProductResponse create(ProductCreateRequest request) {
		SellerProfile owner = findOwnerOrThrow(request.getOwnerId());
		Product product = new Product(
				request.getName().trim(),
				request.getDescription().trim(),
				normalizeTags(request.getTags()),
				owner
		);
		return toResponse(productRepository.save(product));
	}

	@Transactional(readOnly = true)
	public ProductPageResponse findAll(int page, int size) {
		Pageable pageable = buildPageable(page, size);
		return toPageResponse(productRepository.findAll(pageable));
	}

	@Transactional(readOnly = true)
	public ProductResponse findById(Long id) {
		Product product = productRepository.findById(id)
				.orElseThrow(() -> new ProductNotFoundException("Product not found with id: " + id));
		return toResponse(product);
	}

	@Transactional
	public ProductResponse replace(Long id, ProductReplaceRequest request) {
		Product existing = productRepository.findById(id)
				.orElseThrow(() -> new ProductNotFoundException("Product not found with id: " + id));
		SellerProfile newOwner = findOwnerOrThrow(request.getOwnerId());

		existing.setName(request.getName().trim());
		existing.setDescription(request.getDescription().trim());
		existing.setTags(normalizeTags(request.getTags()));
		existing.setOwner(newOwner);

		return toResponse(productRepository.save(existing));
	}

	/**
	 * Partially updates a product listing.
	 * Omitted fields are preserved; explicit {@code null} values are rejected with HTTP 400.
	 * Validation and owner existence checks run before mutating the entity.
	 */
	@Transactional
	public ProductResponse patch(Long id, ProductPatchRequest request) {
		validatePatchRequest(request);

		Product existing = productRepository.findById(id)
				.orElseThrow(() -> new ProductNotFoundException("Product not found with id: " + id));

		SellerProfile newOwner = null;
		if (request.isOwnerIdPresent()) {
			newOwner = findOwnerOrThrow(request.getOwnerId());
		}

		if (request.isNamePresent()) {
			existing.setName(request.getName().trim());
		}

		if (request.isDescriptionPresent()) {
			existing.setDescription(request.getDescription().trim());
		}

		if (request.isTagsPresent()) {
			existing.setTags(normalizeTags(request.getTags()));
		}

		if (request.isOwnerIdPresent()) {
			existing.setOwner(newOwner);
		}

		return toResponse(productRepository.save(existing));
	}

	@Transactional(readOnly = true)
	public ProductPageResponse searchByTag(String tag, int page, int size) {
		String normalizedTag = normalizeSearchTag(tag);
		Pageable pageable = buildPageable(page, size);
		return toPageResponse(productRepository.findDistinctByTag(normalizedTag, pageable));
	}

	@Transactional(readOnly = true)
	public ProductPageResponse findByOwnerId(Long ownerId, int page, int size) {
		Pageable pageable = buildPageable(page, size);
		findOwnerOrThrow(ownerId);
		return toPageResponse(productRepository.findByOwner_Id(ownerId, pageable));
	}

	private void validatePatchRequest(ProductPatchRequest request) {
		Map<String, String> errors = new LinkedHashMap<>();
		if (request.isNamePresent() && request.getName() == null) {
			errors.put("name", "must not be null");
		}
		if (request.isDescriptionPresent() && request.getDescription() == null) {
			errors.put("description", "must not be null");
		}
		if (request.isTagsPresent() && request.getTags() == null) {
			errors.put("tags", "must not be null");
		}
		if (request.isOwnerIdPresent() && request.getOwnerId() == null) {
			errors.put("ownerId", "must not be null");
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

	private SellerProfile findOwnerOrThrow(Long ownerId) {
		return sellerProfileRepository.findById(ownerId)
				.orElseThrow(() -> new SellerProfileNotFoundException(
						"Seller profile (owner) not found with id: " + ownerId
				));
	}

	private List<String> normalizeTags(List<String> tags) {
		Map<String, String> uniqueTags = new LinkedHashMap<>();
		for (String tag : tags) {
			String trimmed = tag.trim();
			uniqueTags.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
		}
		return new ArrayList<>(uniqueTags.values());
	}

	private ProductPageResponse toPageResponse(Page<Product> resultPage) {
		List<ProductResponse> content = resultPage.getContent().stream()
				.map(this::toResponse)
				.toList();
		return new ProductPageResponse(
				content,
				resultPage.getNumber(),
				resultPage.getSize(),
				resultPage.getTotalElements(),
				resultPage.getTotalPages(),
				resultPage.isFirst(),
				resultPage.isLast()
		);
	}

	private ProductResponse toResponse(Product product) {
		return new ProductResponse(
				product.getId(),
				product.getName(),
				product.getDescription(),
				product.getTags(),
				product.getOwner().getId()
		);
	}

}
