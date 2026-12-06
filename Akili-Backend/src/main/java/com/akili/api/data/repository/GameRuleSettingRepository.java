package com.akili.api.data.repository;

import com.akili.api.data.jpa.GameRuleSetting;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface GameRuleSettingRepository extends JpaRepository<GameRuleSetting, String> {

    List<GameRuleSetting> findAllByOrderByKeyAsc();
}
