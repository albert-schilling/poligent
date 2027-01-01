import { HttpResponse, http } from "msw";
import { afterEach, beforeEach, describe, expect, vi } from "vitest";
import { deleteProfile, updateProfile } from "#/profile/profile-store.ts";
import { type ChatEvent, streamChatEvents } from "#/simulation/simulation-handlers.ts";
import { resetSimulation, simulate } from "#/testing/msw-worker.ts";
import { recordConsole } from "#/testing/record-console.ts";
import { recordRequests } from "#/testing/record-requests.ts";
import { renderQuery } from "#/testing/render-query.tsx";
import { test } from "#/testing/test.ts";
import type { ChatAnswer } from "./fetch-chat-answer.ts";
import { type ChatTurn, chatAnswerOptions, useChatAnswer } from "./use-chat-answer.ts";

beforeEach(deleteProfile);
afterEach(() => {
  vi.useRealTimers();
  deleteProfile();
});

function createTurn(question = "Muss ich meine Arbeitszeit erfassen?"): ChatTurn {
  return { id: crypto.randomUUID(), question, language: "de", procedureId: null };
}

/** The start of an answer, as the scenarios `ANSWERING` and `CUT_OFF` send it. */
const PARTIAL: ChatAnswer = { text: "Ihre tägliche Arbeitszeit ", result: null };

describe("useChatAnswer", () => {
  test("returns the text in parts, and the result at the end", async ({ worker }) => {
    const { promise: isContinued, resolve: continueAnswer } = Promise.withResolvers<void>();
    async function* answer(): AsyncGenerator<ChatEvent> {
      yield { name: "text", data: { text: "Ja, " } };
      await isContinued;
      yield { name: "text", data: { text: "vielleicht." } };
      yield { name: "end", data: { outcome: "NOTHING_FOUND" } };
    }
    worker.use(http.post("/api/chat", () => streamChatEvents(answer())));
    const turn = createTurn();
    const { result } = await renderQuery(() => useChatAnswer(turn));

    await expect.poll(() => result.current.data).toEqual({ text: "Ja, ", result: null });
    expect(result.current.isFetching).toBe(true);

    continueAnswer();
    await expect
      .poll(() => result.current.data)
      .toEqual({ text: "Ja, vielleicht.", result: { outcome: "NOTHING_FOUND" } });
    await expect.poll(() => result.current.isFetching).toBe(false);
  });

  test("gives a Verdict with citations and Procedures", async () => {
    updateProfile({ employment: ["EMPLOYEE"] });
    const turn = createTurn();
    const { result } = await renderQuery(() => useChatAnswer(turn));

    await expect
      .poll(() => result.current.data?.result)
      .toMatchObject({
        outcome: "ASSESSED",
        verdict: "RELEVANT",
        citations: [{ procedureIds: ["working-time"] }],
        procedures: [{ id: "working-time", legislativeState: "IN_DELIBERATION" }],
      });
    expect(result.current.data?.text).toMatch(/^Arbeitszeit digital erfassen .* Gruppe\.$/);
  });

  test("gives the answer that nothing was found", async () => {
    simulate("EMPTY");
    const turn = createTurn();
    const { result } = await renderQuery(() => useChatAnswer(turn));

    await expect.poll(() => result.current.data?.result).toEqual({ outcome: "NOTHING_FOUND" });
    expect(result.current.isSuccess).toBe(true);
  });

  test("fails when the answer is cut off, and keeps the text without a result", async () => {
    simulate("CUT_OFF");
    const turn = createTurn();
    const { result } = await renderQuery(() => useChatAnswer(turn));

    await expect.poll(() => result.current.isError).toBe(true);
    expect(result.current.data).toEqual(PARTIAL);
  });

  test("fails when the connection breaks mid-answer", async ({ worker }) => {
    async function* breakOff(): AsyncGenerator<ChatEvent> {
      yield { name: "text", data: { text: PARTIAL.text } };
      throw new Error("connection lost");
    }
    worker.use(http.post("/api/chat", () => streamChatEvents(breakOff())));
    const turn = createTurn();
    const { result } = await renderQuery(() => useChatAnswer(turn));

    await expect.poll(() => result.current.isError).toBe(true);
  });

  test("fails when the backend does, and asks only once", async () => {
    simulate("ERROR");
    const requests = recordRequests();
    const turn = createTurn();
    const { result } = await renderQuery(() => useChatAnswer(turn));

    await expect.poll(() => result.current.error?.message).toMatch("503");
    expect(requests).toHaveLength(1);
  });

  test("fails on a malformed event, without quoting it", async ({ worker }) => {
    const body = "event:text\ndata:private\n\n";
    worker.use(http.post("/api/chat", () => new HttpResponse(body)));
    const turn = createTurn();
    const { result } = await renderQuery(() => useChatAnswer(turn));

    await expect.poll(() => result.current.error?.message).toBe("The response holds no valid JSON");
  });

  test("stops when the user leaves mid-answer, and asks again on return", async () => {
    simulate("ANSWERING");
    const turn = createTurn();
    const { result, client, unmount } = await renderQuery(() => useChatAnswer(turn));
    await expect.poll(() => result.current.data).toEqual(PARTIAL);

    await unmount();
    const { queryKey } = chatAnswerOptions(turn);
    await expect.poll(() => client.getQueryState(queryKey)?.fetchStatus).toBe("idle");
    expect(client.getQueryData(queryKey)).toEqual(PARTIAL);

    resetSimulation();
    const { result: resultOnReturn } = await renderQuery(() => useChatAnswer(turn), client);
    await expect.poll(() => resultOnReturn.current.data?.result).toBeTruthy();
  });

  test.each(["ERROR", "CUT_OFF"] as const)(
    "doesn't ask again on return after %s, only when the user does",
    async (scenario) => {
      simulate(scenario);
      const requests = recordRequests();
      const turn = createTurn();
      const { result, client, unmount } = await renderQuery(() => useChatAnswer(turn));
      await expect.poll(() => result.current.isError).toBe(true);

      await unmount();
      const { result: resultOnReturn } = await renderQuery(() => useChatAnswer(turn), client);
      expect(resultOnReturn.current).toMatchObject({ status: "error", fetchStatus: "idle" });
      expect(requests).toHaveLength(1);

      resetSimulation();
      await resultOnReturn.current.refetch();
      await expect.poll(() => resultOnReturn.current.data?.result).toBeTruthy();
    },
  );

  test("keeps a complete answer for a return hours later", async () => {
    const turn = createTurn();
    const { result, client, unmount } = await renderQuery(() => useChatAnswer(turn));
    await expect.poll(() => result.current.data?.result).toBeTruthy();
    const answer = result.current.data;

    vi.useFakeTimers({ toFake: ["setTimeout", "clearTimeout"] });
    await unmount();
    vi.advanceTimersByTime(24 * 60 * 60_000);
    vi.useRealTimers();

    const { result: resultOnReturn } = await renderQuery(() => useChatAnswer(turn), client);
    expect(resultOnReturn.current).toMatchObject({ data: answer, fetchStatus: "idle" });
  });

  test("sends the question and the Profile only in the body", async () => {
    const logs = recordConsole();
    const requests = recordRequests();
    updateProfile({ employment: ["CIVIL_SERVANT"] });
    const turn = createTurn("Darf mein Chef das?");
    const { result, listKeys } = await renderQuery(() => useChatAnswer(turn));
    await expect.poll(() => result.current.data?.result).toBeTruthy();

    expect(requests).toEqual([
      {
        url: `${location.origin}/api/chat`,
        body: {
          question: "Darf mein Chef das?",
          language: "de",
          procedureId: null,
          profile: { employment: ["CIVIL_SERVANT"] },
        },
      },
    ]);
    expect(listKeys()).toEqual([["chat-answer", turn.id]]);
    expect(logs).toEqual([]);
  });
});
