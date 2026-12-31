"""JDK 21, existing Gradle cache and compiled application classes. No Android build."""
import os
from pathlib import Path
import subprocess

HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[2]
CACHE=Path(os.environ.get("GRADLE_USER_HOME", Path.home()/".gradle"))/"caches/modules-2/files-2.1"
LIBS=[]
for group, artifact, version in (
    ("kotlin", "kotlin-stdlib", "2.1.10"),
    ("kotlinx", "kotlinx-coroutines-core-jvm", "1.10.1"),
    ("kotlinx", "kotlinx-serialization-core-jvm", "1.8.0"),
    ("kotlinx", "kotlinx-serialization-json-jvm", "1.8.0"),
):
    directory=CACHE/("org.jetbrains."+group)/artifact/version
    matches=list(directory.glob("*/"+artifact+"-"+version+".jar"))
    if len(matches)!=1:
        raise SystemExit("Missing or ambiguous local "+artifact)
    LIBS.append(matches[0])
for variant in ("debug","release"):
    classes=ROOT/"android/app/build/tmp/kotlin-classes"/variant
    if not (classes/"com/handscript/app/ai/local/HybridWorksheetSolver.class").is_file():
        raise SystemExit("Missing compiled "+variant+" classes")
    print("Existing classes: "+variant,flush=True)
    subprocess.run(["java","--class-path",os.pathsep.join(map(str,[classes,*LIBS])),
                    str(HERE/"WrongAnswer.java")],check=True)
