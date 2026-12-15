import { Outlet, createRootRoute } from "@tanstack/react-router";

export const Route = createRootRoute({ component: RootLayout });

/** Page frame around every route. */
function RootLayout() {
  return (
    <main>
      <h1>Poligent</h1>
      <Outlet />
    </main>
  );
}
