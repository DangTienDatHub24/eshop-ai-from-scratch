package com.dangtiendat.eshop.ai;

import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.Map;

@Controller
public class AiController {
    private final ObjectProvider<AiShoppingService> assistants;
    private final ObjectProvider<CatalogIndex> indexes;
    public AiController(ObjectProvider<AiShoppingService> assistants, ObjectProvider<CatalogIndex> indexes) {
        this.assistants = assistants; this.indexes = indexes;
    }
    @GetMapping("/assistant")
    public String page(Model model) {
        model.addAttribute("enabled", assistants.getIfAvailable() != null);
        model.addAttribute("maxLength", AiQuestion.MAX_LENGTH);
        return "assistant";
    }
    @PostMapping("/api/assistant") @ResponseBody
    public ResponseEntity<?> ask(@Valid @RequestBody AiQuestion question, HttpSession session) {
        AiShoppingService assistant = assistants.getIfAvailable();
        if (assistant == null) return ResponseEntity.status(503).body(Map.of("message", "Trợ lý AI hiện chưa sẵn sàng."));
        synchronized (session) {
            long now = System.currentTimeMillis();
            long[] quota = (long[]) session.getAttribute("aiQuota");
            if (quota == null || now - quota[0] >= 60000) quota = new long[]{now, 0};
            if (quota[1] >= 12) return ResponseEntity.status(429).header(HttpHeaders.RETRY_AFTER, "60").body(Map.of("message", "Bạn đợi một phút rồi hỏi tiếp nhé."));
            quota[1]++;
            session.setAttribute("aiQuota", quota);
        }
        try { return ResponseEntity.ok(assistant.answer(question.message())); }
        catch (RuntimeException unavailable) { return ResponseEntity.status(502).body(Map.of("message", "Trợ lý đang bận. Bạn thử lại sau nhé.")); }
    }
    @PostMapping("/admin/ai/index")
    public String index(RedirectAttributes flash) {
        CatalogIndex index = indexes.getIfAvailable();
        if (index == null) flash.addFlashAttribute("message", "Chưa bật dịch vụ AI.");
        else {
            try { flash.addFlashAttribute("message", "Đã lập chỉ mục " + index.rebuild() + " sản phẩm."); }
            catch (RuntimeException unavailable) { flash.addFlashAttribute("message", "Không thể cập nhật chỉ mục AI. Vui lòng kiểm tra dịch vụ."); }
        }
        return "redirect:/admin";
    }
}
