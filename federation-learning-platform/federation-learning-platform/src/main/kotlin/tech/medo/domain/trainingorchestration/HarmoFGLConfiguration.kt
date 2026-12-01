package tech.medo.domain.trainingorchestration

internal fun validateHarmoFGL(algorithm: String?, model: String?, profile: String?, secure: Boolean?, mode: String?) {
    if (algorithm != "HARMOFGL_V2" && model != "HARMOFGL_MLP") return
    require(algorithm == "HARMOFGL_V2" && model == "HARMOFGL_MLP") { "Select HARMOFGL_V2 together with HARMOFGL_MLP." }
    require(profile in setOf("pytorch-tabular", "full")) { "HarmoFGL requires the pytorch-tabular or full runtime profile." }
    require(secure != true && (mode == null || mode == "GLOBAL_ONLY")) {
        "HarmoFGL performs server-side personalization on plaintext updates. Disable local adaptation and encrypted aggregation."
    }
}
