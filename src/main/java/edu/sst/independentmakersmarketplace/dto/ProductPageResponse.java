package edu.sst.independentmakersmarketplace.dto;

import java.util.ArrayList;
import java.util.List;

public class ProductPageResponse {

	private List<ProductResponse> content;
	private Integer page;
	private Integer size;
	private Long totalElements;
	private Integer totalPages;
	private Boolean first;
	private Boolean last;

	public ProductPageResponse() {
		this.content = new ArrayList<>();
	}

	public ProductPageResponse(
			List<ProductResponse> content,
			Integer page,
			Integer size,
			Long totalElements,
			Integer totalPages,
			Boolean first,
			Boolean last
	) {
		this.content = content == null ? new ArrayList<>() : new ArrayList<>(content);
		this.page = page;
		this.size = size;
		this.totalElements = totalElements;
		this.totalPages = totalPages;
		this.first = first;
		this.last = last;
	}

	public List<ProductResponse> getContent() {
		return new ArrayList<>(content);
	}

	public Integer getPage() {
		return page;
	}

	public Integer getSize() {
		return size;
	}

	public Long getTotalElements() {
		return totalElements;
	}

	public Integer getTotalPages() {
		return totalPages;
	}

	public Boolean getFirst() {
		return first;
	}

	public Boolean getLast() {
		return last;
	}

}
