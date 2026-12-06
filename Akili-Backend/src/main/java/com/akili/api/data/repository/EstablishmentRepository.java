package com.akili.api.data.repository;

import com.akili.api.data.jpa.Establishment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface EstablishmentRepository extends JpaRepository<Establishment, UUID> {

    List<Establishment> findAllByOrderByNameAsc();

    @Query(value = "select exists(select 1 from akili.establishments where lower(name) = lower(:name) "
            + "and lower(coalesce(city, '')) = lower(coalesce(:city, '')) and (cast(:excludeId as uuid) is null or id <> :excludeId))",
            nativeQuery = true)
    boolean existsByNameAndCity(@Param("name") String name, @Param("city") String city, @Param("excludeId") UUID excludeId);
}
