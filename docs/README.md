# ObCIdian — портфолио лабораторных работ №1–16

Здесь собраны исходные материалы №1–9, два развёрнутых сводных отчёта №10–14 и №15–16, презентация и проверяемые приложения. Документы для редактирования: DOCX, XLSX и GanttProject. Публикационная редакция не содержит неразглашаемых ссылок, личных контактов и сырого экспорта частной доски.

## Указатель

| № | Содержание | Файлы |
|---|---|---|
| 1 | Идея проекта и роли | [DOCX](labs/lr01/LR01.docx) |
| 2 | Устав и критерии успеха | [DOCX](labs/lr02/LR02.docx) |
| 3 | Заинтересованные стороны | [DOCX](labs/lr03/LR03.docx) |
| 4 | Иерархическая структура работ и словарь | [DOCX](labs/lr04/LR04.docx) |
| 5 | Оценка работ: PERT, экспертные оценки и Planning Poker | [Отчёт](labs/lr05/LR05-PERT-Planning-Poker.docx) · [книга расчёта](labs/lr05/LR05-estimates.xlsx) |
| 6 | Диаграмма Ганта, зависимости и критический путь | [Отчёт](labs/lr06/LR06-Gantt-CPM.docx) · [исходник `.gan`](labs/lr06/LR06-ObCIdian.gan) · [таблица CPM](labs/lr06/LR06-CPM.csv) · [поздний календарный срез](evidence/ganttpro-published-2026-12-19.csv) |
| 7 | Назначение ответственности | [RACI](labs/lr07/LR07-RACI.xlsx) |
| 8 | Реестр рисков и меры | [DOCX](labs/lr08/LR08-risk-register.docx) |
| 9 | Освоенный объём и ограничения данных | [Отчёт](labs/lr09/LR09-EVM.docx) · [расчёт](labs/lr09/LR09-EVM.xlsx) |
| 10 | Цель итерации и Sprint Backlog | [Сводный отчёт №10–14](labs/lr10-14/ObCIdian_LR10-14.docx) · [PDF](labs/lr10-14/ObCIdian_LR10-14.pdf) · [Расчёты XLSX](labs/lr10-14/ObCIdian_LR10-14_Calculations.xlsx) |
| 11 | WIP, Lead/Cycle Time и CFD | [Пять подтверждённых цепочек](evidence/project-linked-issue-cycle-sample.csv) · [частичный CFD](evidence/project-linked-issue-cfd.png) |
| 12 | DoD, приёмочные сценарии и дефекты | [Сводный отчёт №10–14](labs/lr10-14/ObCIdian_LR10-14.pdf) · [замер QA](evidence/qa-p95-methodology.md) |
| 13 | Коммуникации, статус, Review и ADR | [Сводный отчёт №10–14](labs/lr10-14/ObCIdian_LR10-14.pdf) |
| 14 | Управление изменениями, влияние и CCB | [Сводный отчёт №10–14](labs/lr10-14/ObCIdian_LR10-14.pdf) |
| 15 | Итоговый анализ: личные цепочки, риски, данные спринта и Git | [Сводный отчёт №15–16](labs/lr15-16/ObCIdian_LR15-16.docx) · [PDF](labs/lr15-16/ObCIdian_LR15-16.pdf) |
| 16 | Проверка результатов, ретроспектива и закрытие | [Сводный отчёт №15–16](labs/lr15-16/ObCIdian_LR15-16.pdf) · [презентация](labs/lr15-16/ObCIdian_Defense_LR15-16.pptx) · [PDF слайдов](labs/lr15-16/ObCIdian_Defense_LR15-16.pdf) · [сценарий показа 3:30](evidence/demo-scenario.md) |

## Проверяемая часть на 19.12.2026

- [Схема Ганта](evidence/ganttpro-plan-overview.png): учебная веха 16.12, защита по плану 11.01, полный диапазон 10.12–15.01. Это даты плана, не даты фактической приёмки.
- [История пяти цепочек](evidence/project-linked-issue-cycle-sample.csv), [числа CFD](evidence/project-linked-issue-cfd.csv), [публичные Issues](evidence/public-issues.csv): Project v2 использован только для 15 связанных Issue-карточек из 37. Полной истории 22 черновиков нет.
- [Данные 30 замеров](evidence/qa-p95-30-runs.csv): локальный стенд, 30/30 правильных ответов, p95 3,977 с по полному HTTP-циклу на одном учебном TXT с последовательной нагрузкой. [Методика](evidence/qa-p95-methodology.md) и [кадр рабочего MVP](evidence/mvp-browser-fork-local.png). Это не многопользовательский SLA, не проверка аудио/профиля и не доказательство формальной приёмки.
- [Источники и границы](evidence/methodology-and-bounds.md): реальный Git/CI, планы разных версий, частичные метрики и неподтверждённые Daily, Review, CCB и подписи. Проекты форм и решения не выданы за состоявшиеся встречи.
