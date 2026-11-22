import pytest

import build
import catalog
import render

build.use_utf8_output()  # Git Bash 에서도 한글 메시지가 깨지지 않게


@pytest.fixture(scope="session")
def recipes() -> dict[str, render.Recipe]:
    return render.load_all()


@pytest.fixture(scope="session")
def rendered(recipes) -> dict:
    """모든 키를 한 번만 합성해 테스트끼리 나눠 쓴다 (BGM 은 다음 단계라 제외)."""
    return {k: render.render(r) for k, r in recipes.items() if r.kind != "bgm"}


@pytest.fixture(scope="session")
def entries() -> dict[str, catalog.Entry]:
    return catalog.by_key()
