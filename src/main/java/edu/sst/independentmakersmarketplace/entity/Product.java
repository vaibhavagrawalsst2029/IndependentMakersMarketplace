package edu.sst.independentmakersmarketplace.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "products")
public class Product {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank
	@Size(min = 2, max = 100)
	@Column(name = "name", nullable = false, length = 255)
	private String name;

	@NotBlank
	@Size(min = 5, max = 1000)
	@Column(name = "description", nullable = false, length = 2000)
	private String description;

	@Size(max = 10)
	@ElementCollection
	@CollectionTable(
			name = "product_tags",
			joinColumns = @JoinColumn(
					name = "product_id",
					nullable = false,
					foreignKey = @ForeignKey(name = "fk_product_tags_product")
			)
	)
	@Column(name = "tag", nullable = false, length = 100)
	private List<String> tags = new ArrayList<>();

	@NotNull
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(
			name = "owner_id",
			nullable = false,
			foreignKey = @ForeignKey(name = "fk_products_owner")
	)
	private SellerProfile owner;

	public Product() {
	}

	public Product(String name, String description, List<String> tags, SellerProfile owner) {
		this.name = name;
		this.description = description;
		this.tags = tags == null ? new ArrayList<>() : new ArrayList<>(tags);
		this.owner = owner;
	}

	public Long getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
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

	public SellerProfile getOwner() {
		return owner;
	}

	public void setOwner(SellerProfile owner) {
		this.owner = owner;
	}

}
