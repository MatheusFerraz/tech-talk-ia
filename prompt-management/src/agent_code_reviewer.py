"""
Simple agent to perform code review using native LangChain.
"""

from dataclasses import dataclass, asdict
from dotenv import load_dotenv
from langchain.chat_models import init_chat_model
from langchain_core.prompts.loading import load_prompt
from langchain_core.output_parsers import StrOutputParser
try:
    from prompt_registry import registry
except ImportError:
    from .prompt_registry import registry

load_dotenv()

@dataclass
class CodeReviewRequest:
    code_diff: str
    language: str = "python"
    repo_rules: str = "Apply general best practices"
    security_level: str = "standard"
    review_focus: str = "general"

request = CodeReviewRequest(
    code_diff="""
    + def calculate_total(items):
    +     total = 0
    +     for item in items:
    +         total = total + item['price'] * item['quantity']
    +     return total
    """,
    language="python",
    repo_rules="Use type hints and docstrings",
    security_level="standard",
    review_focus="quality and performance"
)

prompt = registry.get_prompt("agent-code-reviewer")

prompt_template = load_prompt(prompt.path)

llm = init_chat_model("gpt-5-nano")

chain = prompt_template | llm | StrOutputParser()

print("Starting code review...")
print("-" * 50)

result = chain.invoke(asdict(request))
print(result)
