package edu.sst.independentmakersmarketplace.repository;

import edu.sst.independentmakersmarketplace.entity.SellerProfile;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SellerProfileRepository extends JpaRepository<SellerProfile, Long> {

	@Override
	Page<SellerProfile> findAll(Pageable pageable);

	Optional<SellerProfile> findByEmailIgnoreCase(String email);

	@Query(
			value = "SELECT DISTINCT s FROM SellerProfile s JOIN s.tags t WHERE LOWER(t) = LOWER(:tag)",
			countQuery = "SELECT COUNT(DISTINCT s) FROM SellerProfile s JOIN s.tags t WHERE LOWER(t) = LOWER(:tag)"
	)
	Page<SellerProfile> findDistinctByTag(@Param("tag") String tag, Pageable pageable);

}
