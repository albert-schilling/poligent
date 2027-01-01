import type { PostProcessorModule } from "i18next";

/**
 * The name for the `postProcess` option of `t`, for a term that stands alone or starts a line.
 * i18next only logs a warning for an unknown name, so use this constant instead of the text.
 */
export const CAPITALIZE = "capitalize";

/** Lets i18next capitalize the first letter of a text, after it filled in the variables. */
export const capitalizeProcessor: PostProcessorModule = {
  type: "postProcessor",
  name: CAPITALIZE,
  // `lng` is the language of this call. The translator's own can differ, as with `getFixedT("en")`.
  process: (text, _key, { lng }) => text.replace(/^./u, (letter) => letter.toLocaleUpperCase(lng)),
};
