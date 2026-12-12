package com.airline.service.ai;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.*;
import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.*;
import org.springframework.web.server.ResponseStatusException;

class OpenRouterClientTest {

  HttpServer server;
  ObjectMapper json = new ObjectMapper();
  AtomicReference<String> received = new AtomicReference<>(),
    auth = new AtomicReference<>();
  int code = 200;
  String response;

  @BeforeEach
  void setup() throws Exception {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext("/chat", e -> {
      received.set(
        new String(e.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)
      );
      auth.set(e.getRequestHeaders().getFirst("Authorization"));
      byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
      e.sendResponseHeaders(code, bytes.length);
      e.getResponseBody().write(bytes);
      e.close();
    });
    server.start();
  }

  @AfterEach
  void stop() {
    server.stop(0);
  }

  OpenRouterClient client() {
    return new OpenRouterClient(
      "test-key-not-real",
      "test-model",
      json,
      URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/chat")
    );
  }

  @Test
  void serverSendsBearerAndStrictSchemaThenParsesContent() throws Exception {
    response = json.writeValueAsString(
      Map.of(
        "choices",
        List.of(
          Map.of(
            "finish_reason",
            "stop",
            "message",
            Map.of("content", "{\"intent\":\"HELP\"}")
          )
        )
      )
    );
    assertEquals(
      "HELP",
      client().analyze("system", "input").path("intent").asText()
    );
    assertEquals("Bearer test-key-not-real", auth.get());
    var sent = json.readTree(received.get());
    assertEquals("test-model", sent.path("model").asText());
    assertEquals(4200,sent.path("max_tokens").asInt());
    var properties=sent.path("response_format").path("json_schema").path("schema").path("properties");
    assertTrue(properties.path("intent").path("enum").toString().contains("TRAVEL_PLAN"));
    assertEquals("array",properties.path("travelMemory").path("type").asText());
    assertTrue(
      sent
        .path("response_format")
        .path("json_schema")
        .path("strict")
        .asBoolean()
    );
    assertTrue(sent.path("provider").path("require_parameters").asBoolean());
    assertEquals("string", sent.path("response_format").path("json_schema")
      .path("schema").path("properties").path("answer").path("type").asText());
    assertFalse(
      sent
        .path("response_format")
        .path("json_schema")
        .path("schema")
        .path("additionalProperties")
        .asBoolean()
    );
  }

  @Test
  void providerErrorsAreSanitized() {
    for (int status : new int[] { 401, 402, 429, 500 }) {
      code = status;
      response = "private provider error test-key-not-real";
      var e = assertThrows(ResponseStatusException.class, () ->
        client().analyze("x", "y")
      );
      assertFalse(e.getMessage().contains("test-key"));
      assertEquals(
        status == 429 ? 429 : status == 500 ? 502 : 503,
        e.getStatusCode().value()
      );
    }
  }

  @Test
  void malformedOrTruncatedResponsesFailClosed() {
    for (String body : List.of(
      "not-json",
      "{\"choices\":[]}",
      "{\"choices\":[{\"finish_reason\":\"length\",\"message\":{\"content\":\"{}\"}}]}"
    )) {
      response = body;
      assertEquals(
        502,
        assertThrows(ResponseStatusException.class, () ->
          client().analyze("x", "y")
        )
          .getStatusCode()
          .value()
      );
    }
  }
  @Test void sharedClientAcceptsDriverAndAdminSchemasWithBoundedBudget() throws Exception {
    var reply=Map.of("finish_reason","stop","message",Map.of("content","{\"answer\":\"Báo cáo từ database\"}"));
    response=json.writeValueAsString(Map.of("choices",List.of(reply)));
    var schema=Map.<String,Object>of("type","object","additionalProperties",false,"properties",Map.of("answer",Map.of("type","string")),"required",List.of("answer"));
    assertEquals("Báo cáo từ database",client().structured("admin system","verified facts","aerova_admin",schema,3200).path("answer").asText());
    var sent=json.readTree(received.get());assertEquals("aerova_admin",sent.path("response_format").path("json_schema").path("name").asText());assertEquals(3200,sent.path("max_tokens").asInt());
  }

}
