import { queryOptions, useQuery } from "@tanstack/react-query";
import { getProfile } from "#/profile/profile-store.ts";
import type { ChatRequest } from "./chat-answer.ts";
import { type ChatAnswer, fetchChatAnswer } from "./fetch-chat-answer.ts";

/** One question to the chat. The query key holds the ID, so it must not be derived from the question. */
export type ChatTurn = Omit<ChatRequest, "profile"> & { id: string };

/**
 * The query for the answer to one question. While the answer arrives, its data holds the text so
 * far, with `result: null`. That stays so after an error or after leaving the page.
 *
 * Each request costs an LLM call. So only the user repeats a failed question, and a complete answer
 * stays until the page is closed. Only an answer that was left midway is asked for again, on return.
 */
export function chatAnswerOptions({ id, question, language, procedureId }: ChatTurn) {
  return queryOptions({
    queryKey: ["chat-answer", id],
    queryFn: ({ client, queryKey, signal }): Promise<ChatAnswer> =>
      fetchChatAnswer(
        { question, language, procedureId, profile: getProfile() ?? {} },
        signal,
        (text) => client.setQueryData<ChatAnswer>(queryKey, { text, result: null }),
      ),
    gcTime: Infinity,
    staleTime: ({ state }) => (state.data?.result ? Infinity : 0),
    retry: false,
    // For a failed answer without any text, and for one with the start of it.
    retryOnMount: false,
    refetchOnMount: ({ state }) => state.status !== "error",
    refetchOnWindowFocus: false,
    refetchOnReconnect: false,
  });
}

/** Asks the chat and returns the answer as it arrives. */
export function useChatAnswer(turn: ChatTurn) {
  return useQuery(chatAnswerOptions(turn));
}
