import { createRouter } from "@tanstack/react-router";
import { routeTree } from "./routeTree.gen.ts";

/** The app's router, with the route tree generated from `routes/`. */
export const router = createRouter({ routeTree });

// Registers the router's type, so links and params are type-checked everywhere.
declare module "@tanstack/react-router" {
  interface Register {
    router: typeof router;
  }
}
