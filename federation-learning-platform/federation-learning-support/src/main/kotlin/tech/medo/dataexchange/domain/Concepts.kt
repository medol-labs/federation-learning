package tech.medo.dataexchange.domain

object Concepts {
    data object DataImportJob {
        const val NAME = "DataImportJob"
        val slices = listOf("DataImportJob", "MarkDataImportProcessing", "CompleteDataImport", "FailDataImport")
        val states = listOf("Requested", "Processing", "Completed", "Failed")
    }

    data object DataExportJob {
        const val NAME = "DataExportJob"
        val slices = listOf("MarkDataExportProcessing", "CompleteDataExport", "FailDataExport", "DataExportJob", "DownloadDataExportFile")
        val states = listOf("Requested", "Processing", "Completed", "Failed")
    }
}
