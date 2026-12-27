package edu.sst.independentmakersmarketplace.controller;

import edu.sst.independentmakersmarketplace.dto.SellerProfileCreateRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePageResponse;
import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileReplaceRequest;
import edu.sst.independentmakersmarketplace.dto.SellerProfileResponse;
import edu.sst.independentmakersmarketplace.service.SellerProfileService;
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
@RequestMapping("/api/profiles")
@Validated
public class SellerProfileController {

	private final SellerProfileService sellerProfileService;

	public SellerProfileController(SellerProfileService sellerProfileService) {
		this.sellerProfileService = sellerProfileService;
	}

	@PostMapping
	public ResponseEntity<SellerProfileResponse> create(@Valid @RequestBody SellerProfileCreateRequest request) {
		SellerProfileResponse created = sellerProfileService.create(request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(created.getId())
				.toUri();
		return ResponseEntity.created(location).body(created);
	}

	@GetMapping
	public ResponseEntity<SellerProfilePageResponse> findAll(
			@RequestParam(defaultValue = "0") @Min(value = 0, message = "must be greater than or equal to 0") int page,
			@RequestParam(defaultValue = "10") @Min(value = 1, message = "must be between 1 and 100") @Max(value = 100, message = "must be between 1 and 100") int size
	) {
		return ResponseEntity.ok(sellerProfileService.findAll(page, size));
	}

	@GetMapping("/search")
	public ResponseEntity<SellerProfilePageResponse> searchByTag(
			@RequestParam String tag,
			@RequestParam(defaultValue = "0") @Min(value = 0, message = "must be greater than or equal to 0") int page,
			@RequestParam(defaultValue = "10") @Min(value = 1, message = "must be between 1 and 100") @Max(value = 100, message = "must be between 1 and 100") int size
	) {
		return ResponseEntity.ok(sellerProfileService.searchByTag(tag, page, size));
	}

	@GetMapping("/{id}")
	public ResponseEntity<SellerProfileResponse> findById(
			@PathVariable @Positive(message = "must be a positive integer") Long id
	) {
		return ResponseEntity.ok(sellerProfileService.findById(id));
	}

	@PutMapping("/{id}")
	public ResponseEntity<SellerProfileResponse> replace(
			@PathVariable @Positive(message = "must be a positive integer") Long id,
			@Valid @RequestBody SellerProfileReplaceRequest request
	) {
		return ResponseEntity.ok(sellerProfileService.replace(id, request));
	}

	@PatchMapping("/{id}")
	public ResponseEntity<SellerProfileResponse> patch(
			@PathVariable @Positive(message = "must be a positive integer") Long id,
			@Valid @RequestBody SellerProfilePatchRequest request
	) {
		return ResponseEntity.ok(sellerProfileService.patch(id, request));
	}

}
