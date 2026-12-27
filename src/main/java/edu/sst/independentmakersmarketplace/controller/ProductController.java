package edu.sst.independentmakersmarketplace.controller;

import edu.sst.independentmakersmarketplace.dto.ProductCreateRequest;
import edu.sst.independentmakersmarketplace.dto.ProductPageResponse;
import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import edu.sst.independentmakersmarketplace.dto.ProductReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.ProductResponse;
import edu.sst.independentmakersmarketplace.service.ProductService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/listings")
@Validated
public class ProductController {

	private final ProductService productService;

	public ProductController(ProductService productService) {
		this.productService = productService;
	}

	@PostMapping
	public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductCreateRequest request) {
		ProductResponse created = productService.create(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(created.getId())
				.toUri();
		return ResponseEntity.created(location).body(created);
	}

	@GetMapping
	public ResponseEntity<ProductPageResponse> findAll(
			@RequestParam(defaultValue = "0") @Min(value = 0, message = "must be greater than or equal to 0") int page,
			@RequestParam(defaultValue = "10") @Min(value = 1, message = "must be between 1 and 100") @Max(value = 100, message = "must be between 1 and 100") int size
	) {
		return ResponseEntity.ok(productService.findAll(page, size));
	}

	@GetMapping("/search")
	public ResponseEntity<ProductPageResponse> searchByTag(
			@RequestParam String tag,
			@RequestParam(defaultValue = "0") @Min(value = 0, message = "must be greater than or equal to 0") int page,
			@RequestParam(defaultValue = "10") @Min(value = 1, message = "must be between 1 and 100") @Max(value = 100, message = "must be between 1 and 100") int size
	) {
		return ResponseEntity.ok(productService.searchByTag(tag, page, size));
	}

	@GetMapping("/by-owner/{ownerId}")
	public ResponseEntity<ProductPageResponse> findByOwnerId(
			@PathVariable @Positive(message = "must be a positive integer") Long ownerId,
			@RequestParam(defaultValue = "0") @Min(value = 0, message = "must be greater than or equal to 0") int page,
			@RequestParam(defaultValue = "10") @Min(value = 1, message = "must be between 1 and 100") @Max(value = 100, message = "must be between 1 and 100") int size
	) {
		return ResponseEntity.ok(productService.findByOwnerId(ownerId, page, size));
	}

	@GetMapping("/{id}")
	public ResponseEntity<ProductResponse> findById(
			@PathVariable @Positive(message = "must be a positive integer") Long id
	) {
		return ResponseEntity.ok(productService.findById(id));
	}

	@PutMapping("/{id}")
	public ResponseEntity<ProductResponse> replace(
			@PathVariable @Positive(message = "must be a positive integer") Long id,
			@Valid @RequestBody ProductReplaceRequest request
	) {
		return ResponseEntity.ok(productService.replace(id, request));
	}

	@PatchMapping("/{id}")
	public ResponseEntity<ProductResponse> patch(
			@PathVariable @Positive(message = "must be a positive integer") Long id,
			@Valid @RequestBody ProductPatchRequest request
	) {
		return ResponseEntity.ok(productService.patch(id, request));
	}

}
