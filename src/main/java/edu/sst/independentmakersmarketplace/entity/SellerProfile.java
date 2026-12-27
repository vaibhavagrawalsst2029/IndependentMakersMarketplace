package edu.sst.independentmakersmarketplace.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
		name = "seller_profiles",
		uniqueConstraints = @UniqueConstraint(name = "uk_seller_profiles_email", columnNames = "email")
)
public class SellerProfile {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank
	@Size(min = 2, max = 100)
	@Column(name = "shop_name", nullable = false, length = 255)
	private String shopName;

	@NotBlank
	@Email
	@Size(max = 254)
	@Column(name = "email", nullable = false, length = 255)
	private String email;

	@NotBlank
	@Size(min = 5, max = 1000)
	@Column(name = "description", nullable = false, length = 2000)
	private String description;

	@Size(max = 10)
	@ElementCollection
	@CollectionTable(
			name = "seller_profile_tags",
			joinColumns = @JoinColumn(
					name = "seller_profile_id",
					nullable = false,
					foreignKey = @ForeignKey(name = "fk_seller_profile_tags_profile")
			)
	)
	@Column(name = "tag", nullable = false, length = 100)
	private List<String> tags = new ArrayList<>();

	public SellerProfile() {
	}

	public SellerProfile(String shopName, String email, String description, List<String> tags) {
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

	public void setShopName(String shopName) {
		this.shopName = shopName;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public List<String> getTags() {
		return tags;
	}

	public void setTags(List<String> tags) {
		this.tags = tags == null ? new ArrayList<>() : new ArrayList<>(tags);
	}

}
