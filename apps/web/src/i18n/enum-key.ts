/**
 * Returns the translation key for the value of an enum, such as `dual_student` for `DUAL_STUDENT`.
 * The type keeps the exact value, so a value without a text fails the type check.
 */
export function enumKey<Value extends string>(value: Value): Lowercase<Value> {
  // TypeScript types the result of `toLowerCase()` only as `string`.
  return value.toLowerCase() as Lowercase<Value>;
}
