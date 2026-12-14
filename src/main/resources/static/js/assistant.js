const form = document.querySelector('#assistant-form');
if (form) {
    form.addEventListener('submit', async event => {
        event.preventDefault();
        const button = document.querySelector('#ask-button');
        const answer = document.querySelector('#assistant-answer');
        const sources = document.querySelector('#assistant-sources');
        button.disabled = true;
        answer.textContent = 'Mình đang tìm gợi ý phù hợp…';
        sources.replaceChildren();
        try {
            const header = document.querySelector('meta[name="csrf-header"]').content;
            const token = document.querySelector('meta[name="csrf-token"]').content;
            const response = await fetch(form.action, {
                method: 'POST', headers: { 'Content-Type': 'application/json', [header]: token },
                body: JSON.stringify({ message: document.querySelector('#question').value.trim() })
            });
            const result = await response.json();
            if (!response.ok) throw new Error(result.message || 'Chưa thể nhận phản hồi. Bạn thử lại sau nhé.');
            answer.textContent = result.answer;
            for (const product of result.sources || []) {
                const link = document.createElement('a');
                link.className = 'product-card';
                link.href = `/products/${encodeURIComponent(product.id)}`;
                const title = document.createElement('h3'); title.textContent = product.name;
                const price = document.createElement('p'); price.className = 'price';
                price.textContent = new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(product.price);
                link.append(title, price); sources.append(link);
            }
        } catch (error) { answer.textContent = error.message; }
        finally { button.disabled = false; }
    });
}
