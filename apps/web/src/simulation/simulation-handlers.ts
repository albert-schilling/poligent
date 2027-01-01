import { HttpResponse, type PathParams, http } from "msw";
import type { ChatEvents, ChatRequest } from "#/chat/chat-answer.ts";
import type {
  ProcedureDetail,
  ProcedureRequest,
  ProcedureSummary,
} from "#/procedures/procedure.ts";
import { answerQuestion } from "./answer-question.ts";
import { listProcedures, matchProcedure } from "./procedure-matches.ts";
import { SAMPLE_PROCEDURES, type SampleProcedure } from "./sample-procedures.ts";

/** Waits like a server, for the given milliseconds or for a usual response time. */
type Wait = (milliseconds?: number) => Promise<void>;

/** One server-sent event of the chat's answer. */
export type ChatEvent = {
  [Name in keyof ChatEvents]: { name: Name; data: ChatEvents[Name] };
}[keyof ChatEvents];

/** The pause between two pieces of an answer, in milliseconds. */
const PIECE_DELAY = 40;

/** Answers the requests for Procedures and the chat with the sample data. */
export function createSimulationHandlers(
  wait: Wait,
  samples: readonly SampleProcedure[] = SAMPLE_PROCEDURES,
) {
  return [
    http.post<PathParams, ProcedureRequest>("/api/procedures/matches", async ({ request }) => {
      const { profile } = await request.json();
      await wait();

      return HttpResponse.json<ProcedureSummary[]>(listProcedures(samples, profile));
    }),

    http.post<{ id: string }, ProcedureRequest>(
      "/api/procedures/:id/matches",
      async ({ params, request }) => {
        const { profile } = await request.json();
        await wait();
        const sample = samples.find(({ id }) => id === params.id);
        if (!sample) return new HttpResponse(null, { status: 404 });

        return HttpResponse.json<ProcedureDetail>(matchProcedure(sample, profile));
      },
    ),

    http.post<PathParams, ChatRequest>("/api/chat", async ({ request }) => {
      const answer = answerQuestion(samples, await request.json());
      await wait();

      return streamChatEvents(splitAnswer(answer, wait));
    }),
  ];
}

/** Returns a response that sends each event as soon as it is there, as Spring does. */
export function streamChatEvents(events: AsyncIterator<ChatEvent>): Response {
  const body = new ReadableStream<string>({
    async pull(controller) {
      const { done, value } = await events.next();

      if (done) controller.close();
      else controller.enqueue(`event:${value.name}\ndata:${JSON.stringify(value.data)}\n\n`);
    },
    async cancel() {
      await events.return?.();
    },
  });

  return new HttpResponse(body.pipeThrough(new TextEncoderStream()), {
    headers: { "Content-Type": "text/event-stream" },
  });
}

/** Cuts the text into pieces of a few words, followed by the result. */
async function* splitAnswer(
  { text, result }: ReturnType<typeof answerQuestion>,
  wait: Wait,
): AsyncGenerator<ChatEvent> {
  for (const piece of text.match(/(\S+\s*){1,3}/g) ?? []) {
    yield { name: "text", data: { text: piece } };
    await wait(PIECE_DELAY);
  }

  yield { name: "end", data: result };
}
