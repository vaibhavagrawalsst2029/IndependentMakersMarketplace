package edu.sst.independentmakersmarketplace.dto;

import java.util.ArrayList;
import java.util.List;

public class SellerProfileResponse {

	private Long id;
	private String shopName;
	private String email;
	private String description;
	private List<String> tags;

	public SellerProfileResponse() {
		this.tags = new ArrayList<>();
	}

	public SellerProfileResponse(Long id, String shopName, String email, String description, List<String> tags) {
		this.id = id;
		this.shopName = shopName;
		this.email = email;
		this.description = description;
		this.tags = tags == null ? new ArrayList<>() : new ArrayList<>(tags);
	}

	public Long getId() {
		return id;
	}

	public String getShopName() {
		return shopName;
	}

	public String getEmail() {
		return email;
	}

	public String getDescription() {
		return description;
	}

	public List<String> getTags() {
		return new ArrayList<>(tags);
	}

}
