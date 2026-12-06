package tech.medo.modelrepository.infrastructure.secondary.persistence.personalizedmodelcatalogreadmodel

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import java.util.UUID;
import java.math.BigDecimal;


interface SpringDataPersonalizedModelCatalogReadModelRepository : JpaRepository<PersonalizedModelCatalogReadModelEntity, UUID>, JpaSpecificationExecutor<PersonalizedModelCatalogReadModelEntity> {



}
