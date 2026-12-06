package com.akili.api.data.repository;

import com.akili.api.data.jpa.Level;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LevelRepository extends JpaRepository<Level, Integer> {

    List<Level> findAllByOrderByLevelAsc();
}
