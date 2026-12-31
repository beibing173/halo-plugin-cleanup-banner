import { viteConfig } from "@halo-dev/ui-plugin-bundler-kit/vite";
import path from "path";

export default viteConfig({
  format: "iife",
  vite: {
    resolve: {
      alias: { "@": path.resolve(__dirname, "src") },
    },
  },
});
