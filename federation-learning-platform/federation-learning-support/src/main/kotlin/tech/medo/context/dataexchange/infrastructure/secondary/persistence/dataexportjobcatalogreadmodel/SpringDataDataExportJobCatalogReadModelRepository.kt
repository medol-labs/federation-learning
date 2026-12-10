package tech.medo.dataexchange.infrastructure.secondary.persistence.dataexportjobcatalogreadmodel

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.JpaSpecificationExecutor
import java.util.UUID;
import tech.medo.dataexchange.domain.states.DataExportJobStateEnum;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import com.fasterxml.jackson.annotation.JsonFormat;


interface SpringDataDataExportJobCatalogReadModelRepository : JpaRepository<DataExportJobCatalogReadModelEntity, UUID>, JpaSpecificationExecutor<DataExportJobCatalogReadModelEntity> {



}
