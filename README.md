# Eightfold 2.0.0-alpha.1 (Fabric, Minecraft 1.21.1)

**This code has not been compiled or run yet.** Expect to fix some build errors on the first try.

## البناء (بدون مساحة على جهازك): GitHub
1. اعمل repository جديد على github.com وارفع كل محتويات الفولدر (ومنها فولدر `.github`).
2. افتح تبويب Actions واستنى البناء.
3. نزّل `eightfold-jar` من صفحة البناء. لو فشل، ابعت نص الخطأ.

## البناء على جهازك
فك الضغط في `C:\trasssh` (مسار بدون مسافات) وشغّل `BUILD.bat`.
كل التحميلات بتنزل في `C:\trasssh\.downloads`، ومسح `C:\trasssh` بيمسح المشروع كله.
الناتج في `C:\trasssh\build\libs`. لو فشل ابعت `build-log.txt`.

## التشغيل
تحتاج Minecraft 1.21.1 + Fabric Loader + Fabric API. حط `eightfold-...jar` (مش ملف sources) في فولدر `mods`.
(ملفات اللعبة نفسها بتكون خارج C:\trasssh إلا لو خليت مسار اللعبة جواه من اللانشر.)

## طريقة اللعب
- كل الأدوات في تبويب Eightfold في وضع Creative.
- `Left Alt`: مراوغة.
- Dormant Manacle: يستدعي العنكبوت. زر أيمن عليه يغير العنصر.
- Silk Echo من العناكب. 8 منها + ذهب = Awakening Core.
- حط النواة في اليد التانية واعمل Shift + زر أيمن بالسلاح لتطويره. المهارة من T2.
- `G`: قائمة السجل (الأسلحة والزعماء والدليل).
- الأسلحة العشرة كلها موجودة. كل مهارة بتفتح من T2. الزعماء التسعة موجودين، وكل واحد بيسقط مفتاح اللي بعده (المذبح مكتوب في السجل G).
- Combat Flask: علاج 4 قلوب، شحنتين. Heart Shard من الزعماء، و4 منها = Heart Crystal (+1 قلب، لحد 10).
- `K`: الشخصية وشجرة المهارات (5 فروع) وخانات الـ Artifacts. تلبس القطعة بزر أيمن. الزعماء بيسقطوا قطعتين.
- Haven Seed (Creative فقط): زر أيمن على الأرض يبني ساحة Weaver's Haven. بيمسح اللي فوقها، جربه في عالم اختبار.
- Fang Key: زر أيمن على Mossy Cobblestone في مكان مفتوح لاستدعاء الزعيم.

## الموجود / الناقص
موجود (أساس Milestone 1): سلاحين T0–T5، مراوغة، تفاعلات العناصر، Sync/Overdrive، العنكبوت (هجوم خارج الميدان)، Forest Fang (هجوم الحلقة + Stagger + مرحلة 2 أسرع).
ناقص: الـ NPCs والظهور التلقائي للقرية، الـ Spore Pods، الـ HUD المخصص، الـ 6 stances، وكل Milestones 2–5.
