import { buildServer } from "./api.ts";
const app = await buildServer();
console.log(
  await app.listen({
    host: "127.0.0.1",
    port: Number(process.env.PORT ?? 8080),
  }),
);
