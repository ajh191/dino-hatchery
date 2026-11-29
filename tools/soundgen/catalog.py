"""명세 14절의 소리 목록 = 레시피가 꼭 가져야 할 키. 쓰이는 곳(SOUND_LIST 의 '쓰이는 곳')과 허용 길이를 함께 둔다.

결정(D-246): 레시피 키 ↔ 이 목록이 하나라도 다르면 build 가 실패한다(빠지거나 남는 키).
앱 SoundKey enum(core/sound/SoundKey.kt)과도 하나라도 다르면 build·pytest 가 실패한다(D-261).
"""

from dataclasses import dataclass

SFX_RANGE = (0.03, 1.5)
JINGLE_RANGE = (1.0, 4.0)
ROAR_RANGE = (0.5, 1.5)
LEGENDARY_ROAR_RANGE = (1.2, 1.5)
BGM_RANGE = (60.0, 120.0)
SFX_MAX_BYTES = 100 * 1024

KIND_SFX, KIND_JINGLE, KIND_ROAR, KIND_VOICE, KIND_BGM = "sfx", "jingle", "roar", "voice", "bgm"


@dataclass(frozen=True)
class Entry:
    key: str
    category: str
    usage: str
    kind: str = KIND_SFX
    min_s: float = SFX_RANGE[0]
    max_s: float = SFX_RANGE[1]
    planned: bool = False  # 아직 만들지 않는 소리 (지금은 없음. 새 소리를 목록에 먼저 올릴 때 쓴다)

    @property
    def stereo(self) -> bool:
        return self.kind == KIND_BGM


CATEGORIES = [
    ("ui", "공통 UI"),
    ("reward", "재화·보상"),
    ("hatchery", "부화장"),
    ("dex", "도감"),
    ("runner", "공룡 러닝"),
    ("meteor", "운석 부수기"),
    ("ability", "특수 능력"),
    ("quiz", "퀴즈·미션·탐험"),
    ("affection", "호감도"),
    ("jingle", "짧은 음악(징글)"),
    ("voice", "목소리 그룹(울음소리 대신 재생)"),
    ("roar", "공룡 울음소리"),
    ("bgm", "배경 음악(BGM)"),
]

_SFX = [
    ("ui", "ui_tap", "버튼 누르기"),
    ("ui", "ui_back", "뒤로 가기·닫기"),
    ("ui", "ui_tab", "하단 탭 바꾸기"),
    ("ui", "ui_popup", "팝업이 열릴 때"),
    ("ui", "ui_toggle", "설정 스위치 켜고 끄기"),
    ("ui", "ui_soft_error", "재화 부족 같은 안내 (꾸중처럼 들리지 않게)"),
    ("reward", "coin_get", "골드 받기 (카운트업 동안 짧게 반복 가능)"),
    ("reward", "diamond_get", "다이아 받기"),
    ("reward", "reward_claim", "[받기]·[보상 받기] 버튼"),
    ("reward", "purchase_ok", "상점에서 알·아이템 구매 완료"),
    ("hatchery", "egg_tap_1", "알 두드리기 (변형 1, 피치 ±5% 랜덤)"),
    ("hatchery", "egg_tap_2", "알 두드리기 (변형 2)"),
    ("hatchery", "egg_tap_3", "알 두드리기 (변형 3)"),
    ("hatchery", "egg_crack_1", "균열 1단계 진입 (33%)"),
    ("hatchery", "egg_crack_2", "균열 2단계 진입 (66%)"),
    ("hatchery", "egg_hatch", "알이 깨지는 순간 (다음에 jingle_hatch_* )"),
    ("hatchery", "egg_place", "부화대에 알 올리기"),
    ("hatchery", "item_auto_hammer", "자동 망치 사용 (동작 중에는 작게 반복)"),
    ("hatchery", "item_potion", "부화 물약 사용"),
    ("hatchery", "item_hatch_hammer", "부화 망치 사용"),
    ("dex", "dex_card_open", "공룡 상세 열기"),
    ("runner", "run_jump", "점프"),
    ("runner", "run_double_jump", "2단 점프"),
    ("runner", "run_land", "착지 (아주 작게)"),
    ("runner", "run_slide", "슬라이딩"),
    ("runner", "run_coin_1", "코인 줍기 (연속 1번째)"),
    ("runner", "run_coin_2", "코인 줍기 (연속 2번째, 조금 높게)"),
    ("runner", "run_coin_3", "코인 줍기 (연속 3번째 이후, 더 높게)"),
    ("runner", "run_item", "나뭇잎·알 같은 보너스 아이템 줍기"),
    ("runner", "run_hit", "장애물에 부딪힘"),
    ("runner", "run_break", "능력으로 장애물을 부숨"),
    ("meteor", "meteor_hit_1", "운석 두드리기 (변형 1)"),
    ("meteor", "meteor_hit_2", "운석 두드리기 (변형 2)"),
    ("meteor", "meteor_hit_3", "운석 두드리기 (변형 3)"),
    ("meteor", "meteor_crack", "운석 균열 단계가 바뀔 때"),
    ("meteor", "meteor_break", "운석이 부서짐 (성공)"),
    ("meteor", "timer_tick", "마지막 3초, 1초마다"),
    ("meteor", "helper_tap", "HELPER 보너스로 공룡이 대신 두드림 (meteor_hit 보다 작게)"),
    ("meteor", "meteor_weak_hit", "WEAK_SPOT 약점 명중 (맑고 경쾌하게)"),
    ("meteor", "meteor_combo", "COMBO 단계가 오를 때 (10번째·20번째 탭)"),
    ("meteor", "meteor_finisher", "FINISHER 마무리 구간 시작 (운석이 반짝일 때)"),
    ("ability", "ability_ready", "능력 버튼 쿨타임이 다 참"),
    ("ability", "ability_use", "능력 사용 (전용 소리가 없을 때)"),
    ("ability", "shield_on", "보호막이 생김"),
    ("ability", "shield_break", "보호막이 충돌을 막고 사라짐"),
    ("ability", "revive", "부활 (REVIVE)"),
    ("ability", "ability_charge", "돌진 (CHARGE)"),
    ("ability", "ability_roar", "포효·발구름 (CLEAR_SCREEN)"),
    ("ability", "ability_dig", "땅굴 (DIG)"),
    ("ability", "ability_glide", "활공 (GLIDE)"),
    ("ability", "ability_magnet", "자석 (MAGNET)"),
    ("ability", "ability_slow", "느려짐 (SLOW_TIME)"),
    ("ability", "ability_smash", "꼬리·엄지로 치기 (SMASH_FRONT)"),
    ("ability", "ability_stomp", "밟기 (STOMP)"),
    ("quiz", "quiz_correct", "오늘의 퀴즈 정답"),
    ("quiz", "quiz_wrong", "오늘의 퀴즈 오답 (실망스럽지 않게)"),
    ("quiz", "mission_done", "미션이 완료되는 순간"),
    ("quiz", "expedition_go", "탐험대 출발"),
    ("quiz", "expedition_back", "탐험 완료 보상 받기"),
    ("affection", "pet_stroke", "도감에서 공룡 쓰다듬기 (부드럽고 간지럽게)"),
    ("affection", "snack_eat", "간식을 먹음 (냠냠)"),
    ("affection", "snack_no", "식성에 맞지 않는 간식을 안 먹음 (짧고 부드럽게, 혼내는 느낌 없이)"),
]

_JINGLES = [
    ("jingle_hatch_common", "일반 공룡 부화 공개", (1.0, 2.0)),
    ("jingle_hatch_rare", "희귀 공룡 부화 공개", (2.0, 3.0)),
    ("jingle_hatch_legendary", "전설 공룡 부화 공개 (가장 화려하게, 약 4초)", (3.4, 4.2)),
    ("jingle_new_dino", "처음 만난 공룡 [NEW!]", JINGLE_RANGE),
    ("jingle_result_good", "미니게임 결과 (운석 성공·러닝 종료)", JINGLE_RANGE),
    ("jingle_result_try", "운석 부수기 실패 (\"다시 해 볼까?\")", JINGLE_RANGE),
    ("jingle_milestone", "러닝 기록 달성", JINGLE_RANGE),
    ("jingle_collection", "도감 컬렉션 보상 달성", JINGLE_RANGE),
    ("jingle_all_missions", "일일 미션 3개 모두 완료 보너스", JINGLE_RANGE),
    ("jingle_affection_up", "호감도 하트 단계 상승 (약 2초)", (1.5, 2.6)),
]

VOICE_GROUPS = ["chirp", "raptor", "big", "hum", "grunt", "honk"]

# 명세 7절 30종 (assets/dinosaurs.json 의 id). 전설 5종은 더 길고 풍성하게(14-5).
SPECIES = [
    "eoraptor", "coelophysis", "plateosaurus", "herrerasaurus", "stegosaurus", "archaeopteryx",
    "compsognathus", "kentrosaurus", "dilophosaurus", "allosaurus", "diplodocus", "mamenchisaurus",
    "brachiosaurus", "velociraptor", "iguanodon", "protoceratops", "oviraptor", "gallimimus",
    "pachycephalosaurus", "koreanosaurus", "triceratops", "ankylosaurus", "parasaurolophus",
    "therizinosaurus", "deinonychus", "koreaceratops", "tyrannosaurus", "spinosaurus",
    "giganotosaurus", "argentinosaurus",
]
LEGENDARY = {"brachiosaurus", "tyrannosaurus", "spinosaurus", "giganotosaurus", "argentinosaurus"}

_BGM = [
    ("bgm_main", "부화장·도감·상점·탐험 공용(시작 화면은 음악 없음)", BGM_RANGE),
    ("bgm_runner", "공룡 러닝", BGM_RANGE),
    ("bgm_meteor", "운석 부수기", (25.0, 40.0)),
    ("bgm_quiz", "오늘의 퀴즈", BGM_RANGE),
]


def entries() -> list[Entry]:
    out = [Entry(k, c, u) for c, k, u in _SFX]
    out += [Entry(k, "jingle", u, KIND_JINGLE, *r) for k, u, r in _JINGLES]
    out += [Entry(f"voice_{g}", "voice", f"roar 파일을 못 불러올 때 공룡별 피치로 대신 재생 ({g} 그룹)", KIND_VOICE, *ROAR_RANGE) for g in VOICE_GROUPS]
    for s in SPECIES:
        rng = LEGENDARY_ROAR_RANGE if s in LEGENDARY else ROAR_RANGE
        out.append(Entry(f"roar_{s}", "roar", "도감 상세에서 공룡 터치·부화 공개" + (" (전설: 길고 풍성하게)" if s in LEGENDARY else ""), KIND_ROAR, *rng))
    out += [Entry(k, "bgm", u, KIND_BGM, *r) for k, u, r in _BGM]
    return out


def by_key() -> dict[str, Entry]:
    return {e.key: e for e in entries()}
