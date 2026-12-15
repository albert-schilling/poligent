import { createRouter } from "@tanstack/react-router";
import { routeTree } from "./routeTree.gen.ts";

export const router = createRouter({ routeTree });

// Registers the router's type, so links and params are type-checked everywhere.
declare module "@tanstack/react-router" {
  interface Register {
    router: typeof router;
  }
}
