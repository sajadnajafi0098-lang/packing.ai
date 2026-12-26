import os, re, json
import httpx
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field
from dotenv import load_dotenv

load_dotenv()
app = FastAPI(title="Packaging AI API", version="0.1.0")
app.add_middleware(CORSMiddleware, allow_origins=["*"], allow_methods=["*"], allow_headers=["*"])
,,lklp,plkjji-kjojho jib u   ub b h'classjjnbggb ghi9[kibbhhh h etncv dne5hg4y]
class DesignRequest(BaseModel):
    package_type: str = Field(min_length=2, max_length=80)
    product_name: str = Field(min_length=1, max_length=100)
    description: str = Field(min_length=5, max_length=1200)
    main_color: str = Field(default="#7650B8", pattern=r"^#[0-9A-Fa-f]{6}$")

class DesignResponse(BaseModel):
    title: str
    description: str
    svg: str

@app.get("/health")
async def health():
    return {"ok": True, "service": "Packaging AI"}

def fallback_svg(product, package_type, color):
    product = re.sub(r"[<>&]", "", product)[:28]
    package_type = re.sub(r"[<>&]", "", package_type)[:28]
    return f"""<svg xmlns="http://www.w3.org/2000/svg" width="900" height="1200" viewBox="0 0 900 1200">
<defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop stop-color="{color}"/><stop offset="1" stop-color="#D98BCB"/></linearGradient></defs>
<rect width="900" height="1200" fill="#F8F3F7"/>
<path d="M170 160 Q450 110 730 160 L690 1010 Q450 1080 210 1010 Z" fill="url(#g)" stroke="#B58BD9" stroke-width="8"/>
<path d="M210 230 Q450 185 690 230" fill="none" stroke="#E8CFAF" stroke-width="10"/>
<circle cx="450" cy="480" r="145" fill="#F8F3F7"/>
<text x="450" y="455" font-size="54" text-anchor="middle" fill="#7650B8" font-family="sans-serif" font-weight="bold">PACKAGING</text>
<text x="450" y="520" font-size="46" text-anchor="middle" fill="#7650B8" font-family="sans-serif">{product}</text>
<text x="450" y="850" font-size="30" text-anchor="middle" fill="#FFFFFF" font-family="sans-serif">{package_type}</text>
<text x="450" y="930" font-size="22" text-anchor="middle" fill="#F8F3F7" font-family="sans-serif">DESIGNED WITH PACKAGING AI</text>
</svg>"""

@app.post("/design", response_model=DesignResponse)
async def create_design(req: DesignRequest):
    base = os.getenv("AI_BASE_URL", "").rstrip("/")
    key = os.getenv("AI_API_KEY", "")
    model = os.getenv("AI_MODEL", "gpt-4o-mini")
    if not base or not key:
        return DesignResponse(title=f"پیش‌نمایش {req.product_name}",
            description="کلید API تنظیم نشده؛ این نمونه برداری برای تست رابط کاربری است.",
            svg=fallback_svg(req.product_name, req.package_type, req.main_color))

    system = """Return ONLY valid JSON with keys title, description, svg.
Create a polished editable vector front-panel concept. SVG viewBox must be 0 0 900 1200.
Use vector paths/shapes/text only; no raster images, scripts or external URLs.
Use the requested color and product name. This is a concept, NOT a print-ready dieline."""
    prompt = f"Package: {req.package_type}. Product: {req.product_name}. Brief: {req.description}. Main color: {req.main_color}. Respond in Persian."
    try:
        async with httpx.AsyncClient(timeout=90) as client:
            r = await client.post(base + "/chat/completions",
                headers={"Authorization": f"Bearer {key}", "Content-Type": "application/json"},
                json={"model": model, "temperature": 0.7, "response_format": {"type": "json_object"},
                      "messages": [{"role":"system","content":system},{"role":"user","content":prompt}]})
            r.raise_for_status()
            data = json.loads(r.json()["choices"][0]["message"]["content"])
        svg = data.get("svg", "")
        if not isinstance(svg, str) or "<svg" not in svg or "</svg>" not in svg:
            raise ValueError("Invalid SVG")
        if re.search(r"<script|javascript:|https?://|onload\\s*=|onclick\\s*=", svg, re.I):
            raise ValueError("Unsafe SVG")
        return DesignResponse(title=str(data.get("title","طرح پیشنهادی"))[:100],
                              description=str(data.get("description",""))[:1000], svg=svg)
    except httpx.HTTPStatusError as e:
        raise HTTPException(status_code=502, detail=f"AI provider HTTP {e.response.status_code}")
    except Exception as e:
        raise HTTPException(status_code=502, detail=f"Design generation failed: {type(e).__name__}")
