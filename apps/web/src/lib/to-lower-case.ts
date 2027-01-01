/** `String.toLowerCase()` that keeps the exact type, such as `"dual_student"` for `"DUAL_STUDENT"`. */
export function toLowerCase<Text extends string>(text: Text): Lowercase<Text> {
  // TypeScript types the result of the method only as `string`.
  return text.toLowerCase() as Lowercase<Text>;
}
