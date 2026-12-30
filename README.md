# AskMyNotes

Ask questions about your own text files. This Spring Boot API finds relevant passages locally and sends only the question and matching excerpts to Groq. It returns the answer and the filenames it retrieved.

**Java 21 · Spring Boot 4.2 · Spring AI 2.1 · MiniLM · Groq**

## Try it locally

Install JDK 21 and Maven 3.9+. Obtain a [Groq API key](https://console.groq.com/keys). Set `GROQ_API_KEY` in your environment or IntelliJ run configuration. Keep it out of source control. Optionally set `GROQ_MODEL` to a chat model available to your account. The default is `llama-3.1-8b-instant`.

~~~sh
git clone https://github.com/iamrhl18/aksmynotes.git
cd aksmynotes
mvn spring-boot:run
~~~

The first run downloads the embedding model and tokenizer. Wait for the server to start on 127.0.0.1:8080. In another terminal at the repository root, run these commands. In Windows PowerShell use `curl.exe` in place of `curl`.

~~~sh
curl -F "file=@examples/java.txt" http://127.0.0.1:8080/api/documents/store
curl -G --data-urlencode "question=Who built CareerConnect?" http://127.0.0.1:8080/api/documents/search
curl -H "Content-Type: text/plain" --data "Who built CareerConnect?" http://127.0.0.1:8080/api/ask
~~~

Example answer (wording can vary)

~~~json
{
  "question": "Who built CareerConnect?",
  "answer": "Rahul Kumar built CareerConnect.",
  "retrievedSources": ["java.txt"]
}
~~~

## How retrieval works

1. Upload a UTF-8 text file. The service splits the note into passages with a target of 40 tokens and 5 tokens of overlap, retaining the filename.
2. A local MiniLM model embeds each passage. Spring AI's in-memory SimpleVectorStore keeps the vectors, text and metadata.
3. At question time, semantic search returns up to three passages with cosine similarity of at least 0.35.
4. If no passage qualifies, the API returns “Information not available in your notes.” with an empty source list and skips generation. Otherwise, it asks Groq to answer from the excerpts. Filenames identify retrieved material and do not guarantee that a generated answer is correct.

## API

| Method and route | Input | Output |
| --- | --- | --- |
| POST /api/documents/upload | Multipart field `file` | Decoded text and filename |
| POST /api/documents/chunks | Multipart field `file` | Text passages |
| POST /api/documents/embeddings | Multipart field `file` | Local embedding vectors |
| POST /api/documents/store | Multipart field `file` | Filename and indexed chunk count |
| GET /api/documents/search | Query parameter `question` | Passages, scores and filenames |
| POST /api/ask | Plain text question | Answer and retrieved sources |
| POST /api/chat | Plain text question | Direct Groq reply without retrieval |

In Postman, choose **Body → form-data** and set the field type to **File** for uploads. Only `/store` indexes a note. For questions, choose **Body → raw → Text**. Use files up to 128 KB, fewer than 1,000 chunks and questions up to 2,000 characters.

## Tests and limitations

Run `mvn verify` to compile the app and test upload validation, splitting, search parameters, source attribution and the no-match path. The tests do not require a Groq key. Set `RUN_MODEL_TEST=true` to also start the HTTP server, download MiniLM and test retrieval with a local stand-in for Groq. GitHub Actions runs this test. The sample commands above exercise the live provider separately.

This is a single-user demo bound to localhost. All requests use the same index. It resets on restart, and repeated uploads append passages. Do not expose it publicly without authentication and separate user indexes. Use sample data instead of confidential notes. The direct chat endpoint sends the input to Groq without searching.

[Spring AI embeddings](https://docs.spring.io/spring-ai/reference/integrations/models/transformers.html) · [Groq configuration](https://docs.spring.io/spring-ai/reference/integrations/models/openai-compatible/groq.html)
