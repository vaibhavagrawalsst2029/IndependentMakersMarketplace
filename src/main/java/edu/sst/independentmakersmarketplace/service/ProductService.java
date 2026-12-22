package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.entity.Product;
import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import edu.sst.independentmakersmarketplace.exception.ResourceNotFoundException;
import edu.sst.independentmakersmarketplace.repository.ProductRepository;
import edu.sst.independentmakersmarketplace.repository.SellerProfileRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProductService {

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
	public List<ProductResponse> findAll() {
		return productRepository.findAll().stream()
				.map(this::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public ProductResponse findById(Long id) {
		Product product = productRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
		return toResponse(product);
	}

	@Transactional
	public ProductResponse replace(Long id, ProductReplaceRequest request) {
		Product existing = productRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
		SellerProfile newOwner = findOwnerOrThrow(request.getOwnerId());

		existing.setName(request.getName().trim());
		existing.setDescription(request.getDescription().trim());
		existing.setTags(normalizeTags(request.getTags()));
		existing.setOwner(newOwner);

		return toResponse(productRepository.save(existing));
	}

	/**
	 * Partially updates a product listing.
	 * Fields that are omitted or explicitly set to {@code null} keep their current values.
	 */
	@Transactional
	public ProductResponse patch(Long id, ProductPatchRequest request) {
		Product existing = productRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));

		if (request.getName() != null) {
			existing.setName(request.getName().trim());
		}

		if (request.getDescription() != null) {
			existing.setDescription(request.getDescription().trim());
		}

		if (request.getTags() != null) {
			existing.setTags(normalizeTags(request.getTags()));
		}

		if (request.getOwnerId() != null) {
			existing.setOwner(findOwnerOrThrow(request.getOwnerId()));
		}

		return toResponse(productRepository.save(existing));
	}

	@Transactional(readOnly = true)
	public List<ProductResponse> searchByTag(String tag) {
		if (tag == null || tag.trim().isEmpty()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag query parameter must not be blank");
		}
		return productRepository.findDistinctByTag(tag.trim()).stream()
				.map(this::toResponse)
				.toList();
	}

	@Transactional(readOnly = true)
	public List<ProductResponse> findByOwnerId(Long ownerId) {
		findOwnerOrThrow(ownerId);
		return productRepository.findByOwner_Id(ownerId).stream()
				.map(this::toResponse)
				.toList();
	}

	private SellerProfile findOwnerOrThrow(Long ownerId) {
		return sellerProfileRepository.findById(ownerId)
				.orElseThrow(() -> new ResourceNotFoundException("Seller profile (owner) not found with id: " + ownerId));
	}

	private List<String> normalizeTags(List<String> tags) {
		Map<String, String> uniqueTags = new LinkedHashMap<>();
		for (String tag : tags) {
			String trimmed = tag.trim();
			uniqueTags.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
		}
		return new ArrayList<>(uniqueTags.values());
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
