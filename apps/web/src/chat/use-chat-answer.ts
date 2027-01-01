import { queryOptions, useQuery } from "@tanstack/react-query";
import { getProfile } from "#/profile/profile-store.ts";
import type { ChatRequest } from "./chat-answer.ts";
import { type ChatAnswer, fetchChatAnswer } from "./fetch-chat-answer.ts";

/** One question to the chat. The ID is random, because it stands in the query key for the question. */
export type ChatTurn = Omit<ChatRequest, "profile"> & { id: string };

/**
 * The query for the answer to one question. While the answer arrives, its data holds the text so
 * far, with `result: null`. That stays so after an error or after leaving the page.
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
    // A complete answer is never asked for again. One that was left midway is, on return.
    staleTime: ({ state }) => (state.data?.result ? Infinity : 0),
    // Each try costs an LLM call, so only the user repeats a failed question.
    retry: false,
    refetchOnWindowFocus: false,
    refetchOnReconnect: false,
  });
}

/** Asks the chat and returns the answer as it arrives. */
export function useChatAnswer(turn: ChatTurn) {
  return useQuery(chatAnswerOptions(turn));
}
