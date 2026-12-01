package com.bahrdar_university.incident_reporting_system.repository;

import com.bahrdar_university.incident_reporting_system.entity.IncidentCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoryRepository extends JpaRepository<IncidentCategory, Long> {

    List<IncidentCategory> findByActiveTrueOrderByNameAsc();//active = true የሆኑ ምድቦችን (Categories) ብቻ በፊደል ቅደም ተከተል (A -> Z) ያመጣል

    List<IncidentCategory> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);//አድሚኑ አዲስ ምድብ ሲፈጥር፣ ተመሳሳይ ስም በዳታቤዝ ውስጥ መኖር አለመኖሩን (ትልቅ እና ትንሽ ፊደል ሳይለይ — ለምሳሌ "Theft" እና "theft") ያረጋግጣል።

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
