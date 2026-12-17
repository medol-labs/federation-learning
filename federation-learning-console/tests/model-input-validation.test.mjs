import assert from "node:assert/strict";
import test from "node:test";
import examples from "../src/domain/model-input-examples.json" with { type: "json" };
import { inputError, inputLayout, taskOptions, normalizationFields, missingPolicies } from "../src/domain/model-input-validation.ts";

test("fixed statistics cover each channel once, followed by static inputs", () => {
  const layout = inputLayout("PYTORCH_GRU_CLASSIFIER");
  const spec = {channels:[["a0","a1"]], staticFields:["b"], label:"y"};
  const check = params => inputError(layout, JSON.stringify({...spec, preprocessing:{
    method:"STANDARDIZE_V1", mean:[0,1], std:[1,2], missing:"MASK", ...params
  }}));
  assert.deepEqual(normalizationFields(layout, spec), ["a0, a1","b"]);
  assert.deepEqual(missingPolicies(inputLayout("SKLEARN_LOGISTIC_REGRESSION")), ["REJECT","MEAN"]);
  assert.equal(check({}), "");
  assert.match(check({mean:[1]}), /requires 2/);
  assert.ok(check({std:[0,1]}));
  assert.ok(check({missing:"MEAN"}));
});

test("all exported examples and aliases match their input contracts", () => {
  for (const [code, example] of Object.entries(examples)) {
    const layout = inputLayout(code);
    assert.ok(layout, code);
    assert.ok(taskOptions(code)[example.taskType], code);
    assert.equal(inputError(layout, JSON.stringify(example)), "", code);
    assert.equal(inputError(layout, "") === "", !!layout.optional, code);
    assert.ok(inputError(layout, "{"), code);
    assert.ok(inputError(layout, JSON.stringify({ ...example, unexpected: true })), code);
  }
});

test("explicit tasks constrain classifier output dimensions", () => {
  const code = "PYTORCH_RESNET_CLASSIFIER";
  const check = (taskType, classes) => inputError(inputLayout(code), JSON.stringify({ ...examples[code], taskType, classes }));
  assert.ok(check("BINARY_CLASSIFICATION", ["a", "b", "c"]));
  assert.ok(check("MULTICLASS_CLASSIFICATION", ["a", "b"]));
  assert.equal(check("MULTICLASS_CLASSIFICATION", ["a", "b", "c"]), "");
  assert.ok(check("REGRESSION", ["a", "b"]));
});

test("sequence mappings must match the selected feature schema", () => {
  const layout = inputLayout("PYTORCH_LSTM_CLASSIFIER");
  const schema = {
    features: ["a", "b", "id"].map(featureName => ({
      featureName, dataType: "INTEGER", isIdentifier: featureName === "id",
    })),
    labels: [{ labelName: "y", cardinality: 2 }],
  };
  const check = channels => inputError(layout, JSON.stringify({ channels, staticFields: [], label: "y" }), schema);
  assert.equal(check([["a", "b"]]), "");
  assert.match(check([["a"], ["b", "id"]]), /equal lengths/);
  assert.match(check([["a"], ["a"]]), /Repeated/);
  assert.match(check([["id"]]), /expected id/);
  schema.labels[0].cardinality = 3;
  assert.match(check([["a"]]), /2 classes/);
});
