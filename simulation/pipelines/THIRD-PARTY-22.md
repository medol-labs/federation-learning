# Third-party acceptance: 22 organizations

Use the existing fl-third-party-test deployment on fl-test. Do not start the
other clusters or regenerate approved cases at runtime. Both scenarios use
the same task entry point, but require separate runs and separate case data.
The selected deployment must describe exactly 22 participant slots.

| Selector (under simulation/pipelines) | Participant model | Aggregation | Evidence |
| --- | --- | --- | --- |
| select-third-party-22-global.json | sklearn logistic regression on synthetic CSV | FED_AVG_JSON | Two linked rounds, 22 unique organizations/runtimes, updates and published model artifacts |
| select-third-party-22-personalized.json | DenseNet121 on Tiny ImageNet ImageFolder | FED_AVG_PYTORCH_STATE_DICT | Same round checks plus runtime-local personalized model reference, digest, accuracy and lift per participant |

Before running, verify that the deployed platform aggregator can both aggregate
and **evaluate** the chosen model using a separate fixed holdout. For the image
case also stage the versioned train/val files under
`volumes/datasets/tiny-imagenet-densenet-dev` in the worker workspace.
The fixture manifest checks file hashes before copying to workers.
The current sklearn aggregator cannot evaluate DenseNet. Do not set
`verifiedCapabilities.densenetLocalAdaptationEndToEnd` in a deployment
manifest without a successful train/adapt, aggregate and evaluate preflight.
It is a declaration of verified capability, not a switch that enables it.

From a matching Simulation workspace with the live deployment and baseline
manifests already bound via MEDOL_ENVIRONMENT_MANIFEST and MEDOL_BASELINE_DATA_MANIFEST:

```sh
mode=global # or personalized, after capability verification
export MEDOL_PIPELINE_RUN_ID="third-party-22-$mode-$(date -u +%Y%m%dT%H%M%SZ)"
export MEDOL_CASE_SELECTION="simulation/pipelines/select-third-party-22-$mode.json"
for stage in select-cases prepare-case test; do
  node simulation/src/task.mjs simulation/pipelines/tasks.json "$stage" || break
done
```

In the offline toolkit use `run.sh task` instead of `node simulation/src/task.mjs`.
Use a new run ID for new training; a previous report is not evidence for a new run.
