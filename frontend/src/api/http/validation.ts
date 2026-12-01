import Ajv2020 from "ajv/dist/2020";
import addFormats from "ajv-formats";
import spec from "../../../../docs/06-implementation/openapi.json";
import { ApiError } from "../contracts/types";

export const contractVersion = spec.info.version;

const ajv = new Ajv2020({ strict: false });
addFormats(ajv);
const root = "urn:ecms:responses";
ajv.addSchema({ $id: root, components: spec.components });
type ResponseSpec = {
  content?: { "application/json"?: { schema: { $ref: string } } };
};
const routes = Object.entries(spec.paths).flatMap(([path, ops]) =>
  Object.entries(ops).map(([method, operation]) => ({
    method: method.toUpperCase(),
    path: new RegExp("^" + path.replace(/\{[^}]+\}/g, "[^/]+") + "$"),
    responses: operation.responses as Record<string, ResponseSpec>,
  })),
);
export function validateResponse(
  method: string,
  path: string,
  status: number,
  body: unknown,
) {
  const route = routes.find(
    (r) => r.method === method && r.path.test(path.split("?")[0]!),
  );
  const response = route?.responses[status];
  const ref = response?.content?.["application/json"]?.schema.$ref;
  if (
    !response ||
    (ref ? !ajv.getSchema(root + ref)?.(body) : status !== 204 || body !== null)
  )
    throw new ApiError(
      "INVALID_RESPONSE",
      "The server returned an incompatible response.",
      502,
    );
}
