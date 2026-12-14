package com.dangtiendat.eshop.ai;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import java.util.List;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AiShoppingServiceTest {
    @Test void rejectsInvalidQuestionsBeforeCallingExternalServices() {
        ChatClient client = mock(ChatClient.class);
        CatalogIndex index = mock(CatalogIndex.class);
        ReadOnlyProductTools tools = mock(ReadOnlyProductTools.class);
        AiShoppingService service = new AiShoppingService(client, index, tools);
        for (String value : new String[]{null, "", " ", "a".repeat(351)}) {
            assertThatThrownBy(() -> service.answer(value)).isInstanceOf(IllegalArgumentException.class);
        }
        verifyNoInteractions(client, index, tools);
    }
    @Test void accepts350CharactersAndBuildsPromptWithReadOnlyTools() {
        ChatClient client = mock(ChatClient.class);
        ChatClient.ChatClientRequestSpec prompt = mock(ChatClient.ChatClientRequestSpec.class);
        ChatClient.CallResponseSpec response = mock(ChatClient.CallResponseSpec.class);
        CatalogIndex index = mock(CatalogIndex.class);
        ReadOnlyProductTools tools = mock(ReadOnlyProductTools.class);
        when(index.retrieve(anyString())).thenReturn(List.of());
        when(client.prompt()).thenReturn(prompt);
        when(prompt.system(anyString())).thenReturn(prompt);
        when(prompt.user(anyString())).thenReturn(prompt);
        when(prompt.tools(tools)).thenReturn(prompt);
        when(prompt.call()).thenReturn(response);
        when(response.content()).thenReturn("Tư vấn thử nghiệm");
        assertThat(new AiShoppingService(client, index, tools).answer("a".repeat(350)).answer()).isEqualTo("Tư vấn thử nghiệm");
        verify(prompt).tools(tools);
    }
}
