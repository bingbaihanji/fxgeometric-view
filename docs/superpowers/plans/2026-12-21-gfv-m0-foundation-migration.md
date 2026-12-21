# GFV M0 基础迁移实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 `FXGeometricView` 仓库原地改造为 Maven 多模块工程，原样迁入 GeoGebra 的纯 Java 核心模块并统一改包名为 `com.bingbaihanji.geo.*`，删除 FXGeometricView 旧二进制序列化，跑通 `.ggb` 读写往返冒烟测试。

**Architecture:** 根 POM（`GeoFunVis`）聚合 `fxgeometric-legacy`（现有代码过渡模块）与 `geogebra-*` 系列模块（复制自 GeoGebra 的 `shared/canvas-base`、`shared/renderer-base`、`shared/keyboard-base`、`shared/editor-base`、`shared/common`、`shared/common-jre`、`shared/giac-jni`、`desktop/canvas-desktop`、`desktop/renderer-desktop`）。复制完成后用 Python 脚本统一迁移包名与资源路径。同时建好 `geogebra-canvas-javafx` 与 `gfv-desktop` 骨架模块，供 M1 填充 JavaFX 实现。

**Tech Stack:** Java 17，Maven 3.9（本地仓库在 `D:\develop\maven\apache-maven-3.9.9\repository`，使用 `mvn -o` 离线构建），JUnit 5（5.11.4），GeoGebra 5.4.940.0 源码。

**参考文档：**
- 需求与架构设计：`docs/superpowers/specs/2026-12-21-gfv-requirements-and-architecture-design.md`
- Swing/AWT 兜底清单：`docs/gfv/swing-a2d-fallback.md`

**环境前提：**
- 仓库根目录：`E:\bingbaihanji\FXGeometricView`（Git Bash 路径 `/e/bingbaihanji/FXGeometricView`）
- GeoGebra 源码根目录：`D:/javaProject/github/ggb/geogebra/source`
- 本地仓库可用的关键依赖版本（已核实）：`org.apache:math-cross-platform:3.6.3`、`org.mozilla:rhino:1.8.1`、`org.jspecify:jspecify:1.0.1`、`com.google.j2objc:j2objc-annotations:1.3`、`com.github.spotbugs:spotbugs-annotations:4.10.2`、`org.openjfx:javafx-controls/graphics/swing:17.0.6`、`junit-jupiter:5.11.4`。`javagiac` 编译期由 `geogebra-giac-jni` 源码提供（`shared/giac-jni/src/main/java/javagiac/*`），无需外部主 jar。
- 提交信息规范：中文简要说明，**不加** `feat:`/`fix:` 等前缀；不得出现 `claude` 字样。

---

## Task 0: 提交需求与架构文档

**Files:**
- 已存在：`docs/superpowers/specs/2026-12-21-gfv-requirements-and-architecture-design.md`
- 已存在：`docs/gfv/swing-a2d-fallback.md`

- [ ] **Step 1: 提交文档（只暂存这两个文件，不带入 `.claude`、`bin`、`hs_err` 等无关未跟踪文件）**

```bash
git add docs/superpowers/specs/2026-12-21-gfv-requirements-and-architecture-design.md docs/gfv/swing-a2d-fallback.md
git commit -m "新增 GFV 需求与架构设计文档及 Swing/AWT 兜底清单"
```

---

## Task 1: 根 POM 多模块化与旧代码迁入 `fxgeometric-legacy`

**Files:**
- Move: `src/` → `fxgeometric-legacy/src/`
- Move: `pom.xml` → `fxgeometric-legacy/pom.xml`
- Create: `pom.xml`（父 POM）

- [ ] **Step 1: 移动现有模块文件**

```bash
mkdir -p fxgeometric-legacy
git mv src fxgeometric-legacy/src
git mv pom.xml fxgeometric-legacy/pom.xml
```

- [ ] **Step 2: 修改 `fxgeometric-legacy/pom.xml`**

在 `<modelVersion>` 之后插入 `<parent>`，并保留原 `artifactId`（即 `FXGeometricView`）与原依赖/插件配置：

```xml
    <parent>
        <groupId>com.bingbaihanji</groupId>
        <artifactId>GeoFunVis</artifactId>
        <version>1.0-SNAPSHOT</version>
    </parent>

    <artifactId>FXGeometricView</artifactId>
```

把构建输出目录从 `${project.basedir}/bin` 改为根目录 `bin`：

- `maven-antrun-plugin` 中 `<mkdir dir="${project.basedir}/bin"/>` 改为 `<mkdir dir="${project.parent.basedir}/bin"/>`
- `maven-shade-plugin` 中 `<outputDirectory>${project.basedir}/bin</outputDirectory>` 改为 `<outputDirectory>${project.parent.basedir}/bin</outputDirectory>`

其余内容（`<dependencies>`、`<build>` 中的 compiler/javafx/surefire/antrun/shade 插件、`<properties>`）保持不变。

- [ ] **Step 3: 创建根 `pom.xml`（阶段一仅聚合 `fxgeometric-legacy`）**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xmlns="http://maven.apache.org/POM/4.0.0"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>com.bingbaihanji</groupId>
    <artifactId>GeoFunVis</artifactId>
    <version>1.0-SNAPSHOT</version>
    <packaging>pom</packaging>

    <name>GeoFunVis</name>
    <description>GeoFunVis（GFV）：基于 JavaFX 的 GeoGebra 桌面版复刻，工程父本为 FXGeometricView</description>

    <modules>
        <module>fxgeometric-legacy</module>
    </modules>

    <properties>
        <java.version>17</java.version>
        <maven.compiler.source>17</maven.compiler.source>
        <maven.compiler.target>17</maven.compiler.target>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <javafx.version>17.0.6</javafx.version>
        <junit.version>5.11.4</junit.version>
    </properties>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.openjfx</groupId>
                <artifactId>javafx-graphics</artifactId>
                <version>${javafx.version}</version>
            </dependency>
            <dependency>
                <groupId>org.openjfx</groupId>
                <artifactId>javafx-controls</artifactId>
                <version>${javafx.version}</version>
            </dependency>
            <dependency>
                <groupId>org.openjfx</groupId>
                <artifactId>javafx-swing</artifactId>
                <version>${javafx.version}</version>
            </dependency>
            <dependency>
                <groupId>org.junit.jupiter</groupId>
                <artifactId>junit-jupiter-api</artifactId>
                <version>${junit.version}</version>
                <scope>test</scope>
            </dependency>
            <dependency>
                <groupId>org.junit.jupiter</groupId>
                <artifactId>junit-jupiter-engine</artifactId>
                <version>${junit.version}</version>
                <scope>test</scope>
            </dependency>
            <dependency>
                <groupId>org.apache</groupId>
                <artifactId>math-cross-platform</artifactId>
                <version>3.6.3</version>
            </dependency>
            <dependency>
                <groupId>org.mozilla</groupId>
                <artifactId>rhino</artifactId>
                <version>1.8.1</version>
            </dependency>
            <dependency>
                <groupId>org.jspecify</groupId>
                <artifactId>jspecify</artifactId>
                <version>1.0.1</version>
            </dependency>
            <dependency>
                <groupId>com.google.j2objc</groupId>
                <artifactId>j2objc-annotations</artifactId>
                <version>1.3</version>
            </dependency>
            <dependency>
                <groupId>com.github.spotbugs</groupId>
                <artifactId>spotbugs-annotations</artifactId>
                <version>4.10.2</version>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <build>
        <pluginManagement>
            <plugins>
                <plugin>
                    <groupId>org.apache.maven.plugins</groupId>
                    <artifactId>maven-compiler-plugin</artifactId>
                    <version>3.13.0</version>
                    <configuration>
                        <source>${java.version}</source>
                        <target>${java.version}</target>
                        <encoding>UTF-8</encoding>
                    </configuration>
                </plugin>
                <plugin>
                    <groupId>org.apache.maven.plugins</groupId>
                    <artifactId>maven-resources-plugin</artifactId>
                    <version>3.3.1</version>
                    <configuration>
                        <encoding>UTF-8</encoding>
                    </configuration>
                </plugin>
                <plugin>
                    <groupId>org.apache.maven.plugins</groupId>
                    <artifactId>maven-jar-plugin</artifactId>
                    <version>3.4.1</version>
                </plugin>
                <plugin>
                    <groupId>org.apache.maven.plugins</groupId>
                    <artifactId>maven-surefire-plugin</artifactId>
                    <version>3.0.0-M9</version>
                </plugin>
                <plugin>
                    <groupId>org.apache.maven.plugins</groupId>
                    <artifactId>maven-clean-plugin</artifactId>
                    <version>3.3.2</version>
                </plugin>
                <plugin>
                    <groupId>org.apache.maven.plugins</groupId>
                    <artifactId>maven-install-plugin</artifactId>
                    <version>3.1.3</version>
                </plugin>
            </plugins>
        </pluginManagement>
    </build>
</project>
```

- [ ] **Step 4: 运行旧模块测试验证基线**

Run: `mvn -q -o -pl fxgeometric-legacy test`
Expected: 退出码 0（现有 4 个测试类全部通过）。

- [ ] **Step 5: Commit**

```bash
git add pom.xml fxgeometric-legacy
git commit -m "重构工程为 Maven 多模块结构，旧应用迁入 fxgeometric-legacy 模块"
```

---

## Task 2: 原样复制 GeoGebra 平台无关模块源码

**Files:**
- Create: `geogebra-canvas-base/src/main/java/**`
- Create: `geogebra-renderer-base/src/main/java/**`
- Create: `geogebra-keyboard-base/src/main/java/**`
- Create: `geogebra-editor-base/src/main/java/**`（含 javacc 生成源码）
- Create: `geogebra-common/src/main/java/**`、`geogebra-common/src/main/resources/**`（含 javacc 生成源码）
- Create: `geogebra-common-jre/src/main/java/**`、`geogebra-common-jre/src/main/resources/**`
- Create: `geogebra-giac-jni/src/main/java/**`
- Create: `geogebra-canvas-desktop/src/main/java/**`
- Create: `geogebra-renderer-desktop/src/main/java/**`、`geogebra-renderer-desktop/src/main/resources/**`

> 本阶段**不做任何修改**，原样复制（包名暂为 `org.geogebra.*`），下一步统一用脚本改包名。

- [ ] **Step 1: 复制源码与资源**

```bash
GGB="D:/javaProject/github/ggb/geogebra/source"

mkdir -p geogebra-canvas-base/src/main/java
cp -r "$GGB/shared/canvas-base/src/main/java/." geogebra-canvas-base/src/main/java/

mkdir -p geogebra-renderer-base/src/main/java
cp -r "$GGB/shared/renderer-base/src/main/java/." geogebra-renderer-base/src/main/java/

mkdir -p geogebra-keyboard-base/src/main/java
cp -r "$GGB/shared/keyboard-base/src/main/java/." geogebra-keyboard-base/src/main/java/

mkdir -p geogebra-editor-base/src/main/java
cp -r "$GGB/shared/editor-base/src/main/java/." geogebra-editor-base/src/main/java/
cp -r "$GGB/shared/editor-base/build/generated/javacc/." geogebra-editor-base/src/main/java/

mkdir -p geogebra-common/src/main/java geogebra-common/src/main/resources
cp -r "$GGB/shared/common/src/main/java/." geogebra-common/src/main/java/
cp -r "$GGB/shared/common/build/generated/javacc/." geogebra-common/src/main/java/
cp -r "$GGB/shared/common/src/main/resources/." geogebra-common/src/main/resources/

mkdir -p geogebra-common-jre/src/main/java geogebra-common-jre/src/main/resources
cp -r "$GGB/shared/common-jre/src/main/java/." geogebra-common-jre/src/main/java/
cp -r "$GGB/shared/common-jre/src/main/resources/." geogebra-common-jre/src/main/resources/

mkdir -p geogebra-giac-jni/src/main/java
cp -r "$GGB/shared/giac-jni/src/main/java/." geogebra-giac-jni/src/main/java/

mkdir -p geogebra-canvas-desktop/src/main/java
cp -r "$GGB/desktop/canvas-desktop/src/main/java/." geogebra-canvas-desktop/src/main/java/

mkdir -p geogebra-renderer-desktop/src/main/java geogebra-renderer-desktop/src/main/resources
cp -r "$GGB/desktop/renderer-desktop/src/main/java/." geogebra-renderer-desktop/src/main/java/
cp -r "$GGB/desktop/renderer-desktop/src/main/resources/." geogebra-renderer-desktop/src/main/resources/
```

- [ ] **Step 2: 校验复制完整性**

Run:
```bash
for spec in \
  "geogebra-canvas-base:35" \
  "geogebra-renderer-base:522" \
  "geogebra-keyboard-base:38" \
  "geogebra-editor-base:107" \
  "geogebra-common:3799" \
  "geogebra-common-jre:48" \
  "geogebra-giac-jni:6" \
  "geogebra-canvas-desktop:30" \
  "geogebra-renderer-desktop:14"; do
  m="${spec%%:*}"; expected="${spec##*:}"
  actual=$(find "$m/src/main/java" -name "*.java" | wc -l | tr -d ' ')
  echo "$m: java=$actual (期望 $expected)"
  [ "$actual" = "$expected" ] || echo "  !!! 数量不符"
done
echo "resources: common=$(find geogebra-common/src/main/resources -type f | wc -l) 期望 1510, common-jre=$(find geogebra-common-jre/src/main/resources -type f | wc -l) 期望 398, renderer-desktop=$(find geogebra-renderer-desktop/src/main/resources -type f | wc -l) 期望 49"
```
Expected: 所有 java 数量相符；resources 分别为 1510 / 398 / 49。

---

## Task 3: 为复制模块创建 `pom.xml` 并完成首次编译

**Files:**
- Create: `geogebra-canvas-base/pom.xml`
- Create: `geogebra-renderer-base/pom.xml`
- Create: `geogebra-keyboard-base/pom.xml`
- Create: `geogebra-editor-base/pom.xml`
- Create: `geogebra-common/pom.xml`
- Create: `geogebra-common-jre/pom.xml`
- Create: `geogebra-giac-jni/pom.xml`
- Create: `geogebra-canvas-desktop/pom.xml`
- Create: `geogebra-renderer-desktop/pom.xml`
- Modify: `pom.xml`（modules 增加上述 9 个模块）

> 每个模块的 `pom.xml` 必须含 `<description>` 说明模块作用。

- [ ] **Step 1: 创建 `geogebra-canvas-base/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>com.bingbaihanji</groupId>
        <artifactId>GeoFunVis</artifactId>
        <version>1.0-SNAPSHOT</version>
    </parent>
    <artifactId>geogebra-canvas-base</artifactId>
    <description>GeoGebra 图形绘制抽象层：G* 绘图接口与 AwtFactory，与平台无关（移植自 GeoGebra shared/canvas-base）</description>
    <dependencies>
        <dependency>
            <groupId>org.jspecify</groupId>
            <artifactId>jspecify</artifactId>
        </dependency>
        <dependency>
            <groupId>com.github.spotbugs</groupId>
            <artifactId>spotbugs-annotations</artifactId>
        </dependency>
    </dependencies>
</project>
```

- [ ] **Step 2: 创建 `geogebra-renderer-base/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>com.bingbaihanji</groupId>
        <artifactId>GeoFunVis</artifactId>
        <version>1.0-SNAPSHOT</version>
    </parent>
    <artifactId>geogebra-renderer-base</artifactId>
    <description>retex LaTeX 公式排版共享层，与平台无关（移植自 GeoGebra shared/renderer-base）</description>
    <dependencies>
        <dependency>
            <groupId>com.bingbaihanji</groupId>
            <artifactId>geogebra-canvas-base</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>org.jspecify</groupId>
            <artifactId>jspecify</artifactId>
        </dependency>
        <dependency>
            <groupId>com.google.j2objc</groupId>
            <artifactId>j2objc-annotations</artifactId>
        </dependency>
    </dependencies>
</project>
```

- [ ] **Step 3: 创建 `geogebra-keyboard-base/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>com.bingbaihanji</groupId>
        <artifactId>GeoFunVis</artifactId>
        <version>1.0-SNAPSHOT</version>
    </parent>
    <artifactId>geogebra-keyboard-base</artifactId>
    <description>虚拟键盘与键盘布局的共享定义（移植自 GeoGebra shared/keyboard-base）</description>
</project>
```

- [ ] **Step 4: 创建 `geogebra-editor-base/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>com.bingbaihanji</groupId>
        <artifactId>GeoFunVis</artifactId>
        <version>1.0-SNAPSHOT</version>
    </parent>
    <artifactId>geogebra-editor-base</artifactId>
    <description>数学公式编辑器共享内核：MathField、公式模板与 LaTeX 解析（移植自 GeoGebra shared/editor-base）</description>
    <dependencies>
        <dependency>
            <groupId>com.bingbaihanji</groupId>
            <artifactId>geogebra-renderer-base</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>org.jspecify</groupId>
            <artifactId>jspecify</artifactId>
        </dependency>
        <dependency>
            <groupId>com.google.j2objc</groupId>
            <artifactId>j2objc-annotations</artifactId>
        </dependency>
    </dependencies>
</project>
```

- [ ] **Step 5: 创建 `geogebra-common/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>com.bingbaihanji</groupId>
        <artifactId>GeoFunVis</artifactId>
        <version>1.0-SNAPSHOT</version>
    </parent>
    <artifactId>geogebra-common</artifactId>
    <description>GeoGebra 平台无关数学内核：代数、几何对象、算法、命令、XML 序列化与抽象 GUI 模型（移植自 GeoGebra shared/common）</description>
    <dependencies>
        <dependency>
            <groupId>com.bingbaihanji</groupId>
            <artifactId>geogebra-keyboard-base</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>com.bingbaihanji</groupId>
            <artifactId>geogebra-editor-base</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>com.bingbaihanji</groupId>
            <artifactId>geogebra-renderer-base</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>com.bingbaihanji</groupId>
            <artifactId>geogebra-canvas-base</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>org.apache</groupId>
            <artifactId>math-cross-platform</artifactId>
        </dependency>
        <dependency>
            <groupId>org.jspecify</groupId>
            <artifactId>jspecify</artifactId>
        </dependency>
        <dependency>
            <groupId>com.google.j2objc</groupId>
            <artifactId>j2objc-annotations</artifactId>
        </dependency>
        <dependency>
            <groupId>com.github.spotbugs</groupId>
            <artifactId>spotbugs-annotations</artifactId>
        </dependency>
    </dependencies>
</project>
```

- [ ] **Step 6: 创建 `geogebra-common-jre/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>com.bingbaihanji</groupId>
        <artifactId>GeoFunVis</artifactId>
        <version>1.0-SNAPSHOT</version>
    </parent>
    <artifactId>geogebra-common-jre</artifactId>
    <description>GeoGebra 的 JRE 平台实现：XML 读写、本地化语言包、Rhino 脚本、Giac CAS 绑定与无界面 App 基类（移植自 GeoGebra shared/common-jre）</description>
    <dependencies>
        <dependency>
            <groupId>com.bingbaihanji</groupId>
            <artifactId>geogebra-common</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>com.bingbaihanji</groupId>
            <artifactId>geogebra-editor-base</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>com.bingbaihanji</groupId>
            <artifactId>geogebra-renderer-base</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>com.bingbaihanji</groupId>
            <artifactId>geogebra-giac-jni</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>org.mozilla</groupId>
            <artifactId>rhino</artifactId>
        </dependency>
        <dependency>
            <groupId>org.jspecify</groupId>
            <artifactId>jspecify</artifactId>
        </dependency>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter-api</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter-engine</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>com.bingbaihanji</groupId>
            <artifactId>geogebra-canvas-desktop</artifactId>
            <version>${project.version}</version>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

- [ ] **Step 7: 创建 `geogebra-giac-jni/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>com.bingbaihanji</groupId>
        <artifactId>GeoFunVis</artifactId>
        <version>1.0-SNAPSHOT</version>
    </parent>
    <artifactId>geogebra-giac-jni</artifactId>
    <description>Giac 计算机代数系统的 JNI Java 绑定（移植自 GeoGebra shared/giac-jni）</description>
</project>
```

- [ ] **Step 8: 创建 `geogebra-canvas-desktop/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>com.bingbaihanji</groupId>
        <artifactId>GeoFunVis</artifactId>
        <version>1.0-SNAPSHOT</version>
    </parent>
    <artifactId>geogebra-canvas-desktop</artifactId>
    <description>过渡期 AWT 版 G* 与 AwtFactory 实现，供 renderer-desktop 与无界面测试使用（移植自 GeoGebra desktop/canvas-desktop，已登记 Swing/AWT 兜底清单）</description>
    <dependencies>
        <dependency>
            <groupId>com.bingbaihanji</groupId>
            <artifactId>geogebra-canvas-base</artifactId>
            <version>${project.version}</version>
        </dependency>
    </dependencies>
</project>
```

- [ ] **Step 9: 创建 `geogebra-renderer-desktop/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>com.bingbaihanji</groupId>
        <artifactId>GeoFunVis</artifactId>
        <version>1.0-SNAPSHOT</version>
    </parent>
    <artifactId>geogebra-renderer-desktop</artifactId>
    <description>过渡期 AWT 离屏 LaTeX 渲染实现（移植自 GeoGebra desktop/renderer-desktop，已登记 Swing/AWT 兜底清单）</description>
    <dependencies>
        <dependency>
            <groupId>com.bingbaihanji</groupId>
            <artifactId>geogebra-renderer-base</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>com.bingbaihanji</groupId>
            <artifactId>geogebra-canvas-desktop</artifactId>
            <version>${project.version}</version>
        </dependency>
    </dependencies>
</project>
```

- [ ] **Step 10: 在根 `pom.xml` 的 `<modules>` 中加入 9 个模块**

```xml
    <modules>
        <module>geogebra-canvas-base</module>
        <module>geogebra-renderer-base</module>
        <module>geogebra-keyboard-base</module>
        <module>geogebra-editor-base</module>
        <module>geogebra-common</module>
        <module>geogebra-giac-jni</module>
        <module>geogebra-common-jre</module>
        <module>geogebra-canvas-desktop</module>
        <module>geogebra-renderer-desktop</module>
        <module>fxgeometric-legacy</module>
    </modules>
```

- [ ] **Step 11: 编译复制模块（此时包名仍为 `org.geogebra.*`）**

Run: `mvn -o -pl geogebra-common-jre,geogebra-renderer-desktop -am test-compile`
Expected: `BUILD SUCCESS`。
若出现依赖 API 版本差异导致的编译错误：先看完整报错（去掉 `-q`），优先在根 POM `dependencyManagement` 中调整版本或做最小适配后重跑，直到 `BUILD SUCCESS`。

- [ ] **Step 12: Commit**

```bash
git add pom.xml geogebra-canvas-base geogebra-renderer-base geogebra-keyboard-base geogebra-editor-base geogebra-common geogebra-common-jre geogebra-giac-jni geogebra-canvas-desktop geogebra-renderer-desktop
git commit -m "迁入 GeoGebra 平台无关核心模块源码与 Maven 配置"
```

---

## Task 4: Python 脚本统一迁移包名到 `com.bingbaihanji.geo`

**Files:**
- Create: `scripts/migrate/rename_geogebra_package.py`
- Modify: 9 个 `geogebra-*` 模块的全部源码、资源目录与文本内容

- [ ] **Step 1: 创建迁移脚本 `scripts/migrate/rename_geogebra_package.py`**

```python
#!/usr/bin/env python3
"""将复制进来的 GeoGebra 源码包名 org.geogebra 统一迁移为 com.bingbaihanji.geo。

处理范围：
1. 目录迁移：src/main/{java,resources}/org/geogebra -> src/main/{java,resources}/com/bingbaihanji/geo
2. 文本替换（按字节替换，保留原换行符）：
   - "org.geogebra" -> "com.bingbaihanji.geo"（package/import/全限定名/ResourceBundle 基名/反射字符串）
   - "org/geogebra" -> "com/bingbaihanji/geo"（资源路径字符串）
不修改 com.himamis.retex.*、edu.uci.ics.jung.*、javagiac.*、org.apache.* 等第三方包。
脚本可重复执行（幂等）。
"""

from pathlib import Path
import shutil
import sys

REPO_ROOT = Path(__file__).resolve().parents[2]

MODULES = [
    "geogebra-canvas-base",
    "geogebra-renderer-base",
    "geogebra-keyboard-base",
    "geogebra-editor-base",
    "geogebra-common",
    "geogebra-common-jre",
    "geogebra-giac-jni",
    "geogebra-canvas-desktop",
    "geogebra-renderer-desktop",
]

TEXT_SUFFIXES = {".java", ".properties", ".xml", ".css", ".fxml", ".txt", ".json"}

OLD_DOT = b"org.geogebra"
NEW_DOT = b"com.bingbaihanji.geo"
OLD_SLASH = b"org/geogebra"
NEW_SLASH = b"com/bingbaihanji/geo"


def move_package_dirs(root: Path) -> int:
    moved = 0
    candidates = [
        p for p in root.rglob("geogebra")
        if p.is_dir() and p.parent.name == "org"
    ]
    for path in sorted(candidates, key=lambda d: len(d.parts), reverse=True):
        org_dir = path.parent
        base = org_dir.parent
        target_parent = base / "com" / "bingbaihanji"
        target = target_parent / "geo"
        target_parent.mkdir(parents=True, exist_ok=True)
        if target.exists():
            for child in path.iterdir():
                dest = target / child.name
                if dest.exists():
                    raise RuntimeError(f"目标已存在，拒绝覆盖: {dest}")
                shutil.move(str(child), str(dest))
            path.rmdir()
        else:
            shutil.move(str(path), str(target))
        try:
            org_dir.rmdir()
        except OSError:
            pass
        moved += 1
    return moved


def replace_in_text_files(root: Path) -> int:
    changed = 0
    for f in root.rglob("*"):
        if f.is_file() and f.suffix.lower() in TEXT_SUFFIXES:
            data = f.read_bytes()
            new = data.replace(OLD_DOT, NEW_DOT).replace(OLD_SLASH, NEW_SLASH)
            if new != data:
                f.write_bytes(new)
                changed += 1
    return changed


def main() -> int:
    total_dirs = 0
    total_files = 0
    for module in MODULES:
        root = REPO_ROOT / module
        if not root.is_dir():
            print(f"跳过不存在的模块: {module}")
            continue
        dirs = move_package_dirs(root)
        files = replace_in_text_files(root)
        print(f"{module}: 迁移包目录 {dirs} 个，修改文本文件 {files} 个")
        total_dirs += dirs
        total_files += files
    print(f"完成：包目录 {total_dirs} 个，文本文件 {total_files} 个")
    return 0


if __name__ == "__main__":
    sys.exit(main())
```

- [ ] **Step 2: 执行迁移脚本**

Run: `python scripts/migrate/rename_geogebra_package.py`
Expected: 输出各模块迁移数量，最终 `完成：包目录 N 个，文本文件 M 个`（N >= 9，覆盖各模块 java/resources 下的 `org/geogebra` 目录）。

- [ ] **Step 3: 校验无残留**

Run:
```bash
grep -rn "org\.geogebra\|org/geogebra" geogebra-*/src || echo "OK: 无 org.geogebra 残留"
find geogebra-* -path "*org/geogebra*" | head || true
```
Expected: 输出 `OK: 无 org.geogebra 残留`，`find` 无结果。

同时确认未误改第三方包（应仍有结果）：
```bash
grep -rl "com.himamis.retex" geogebra-renderer-base/src/main/java | head -1
```
Expected: 至少输出 1 个文件路径。

- [ ] **Step 4: 重新编译验证**

Run: `mvn -o -pl geogebra-common-jre,geogebra-renderer-desktop -am test-compile`
Expected: `BUILD SUCCESS`。

- [ ] **Step 5: Commit**

```bash
git add scripts/migrate/rename_geogebra_package.py geogebra-canvas-base geogebra-renderer-base geogebra-keyboard-base geogebra-editor-base geogebra-common geogebra-common-jre geogebra-giac-jni geogebra-canvas-desktop geogebra-renderer-desktop
git commit -m "迁移 GeoGebra 源码包名到 com.bingbaihanji.geo 并新增迁移脚本"
```

---

## Task 5: 删除 FXGeometricView 旧二进制序列化（`.fxgeo`）

**Files:**
- Delete: `fxgeometric-legacy/src/main/java/com/bingbaihanji/io/ObjectData.java`
- Delete: `fxgeometric-legacy/src/main/java/com/bingbaihanji/io/ProjectData.java`
- Delete: `fxgeometric-legacy/src/main/java/com/bingbaihanji/io/ProjectFileManager.java`
- Modify: `fxgeometric-legacy/src/main/java/com/bingbaihanji/InitView.java`

- [ ] **Step 1: 删除旧序列化包**

```bash
git rm -r fxgeometric-legacy/src/main/java/com/bingbaihanji/io
```

- [ ] **Step 2: 修改 `InitView.java`**

删除以下 import 行：
```java
import com.bingbaihanji.io.ProjectData;
import com.bingbaihanji.io.ProjectFileManager;
import com.bingbaihanji.util.PointNameManager;
import com.bingbaihanji.geometry.WorldObject;
import javafx.stage.FileChooser;
import java.io.File;
```

把 `createMainLayout()` 中的调用：
```java
        // 绑定文件菜单事件
        bindFileMenuEvents(menuView, gridChartPane, drawingController);
```
改为：
```java
        // 绑定文件菜单事件
        bindFileMenuEvents(menuView);
```

将整个 `bindFileMenuEvents(...)` 方法（原保存/打开实现）替换为：
```java
    /**
     * 绑定文件菜单事件
     * <p>
     * FXGeometricView 旧的 .fxgeo 二进制序列化已删除，
     * 序列化统一改用 GeoGebra 的 .ggb 体系，将在 GFV 桌面壳（M1）中提供。
     */
    private void bindFileMenuEvents(MenuView menuView) {
        menuView.setOnSaveProjectAction(() -> showInfoAlert("序列化已迁移",
                "旧的 .fxgeo 二进制序列化已删除。\n保存功能将使用 GeoGebra 的 .ggb 格式，在 GFV 桌面壳（M1）中提供。"));
        menuView.setOnOpenProjectAction(() -> showInfoAlert("序列化已迁移",
                "旧的 .fxgeo 二进制序列化已删除。\n打开功能将使用 GeoGebra 的 .ggb 格式，在 GFV 桌面壳（M1）中提供。"));
    }
```

删除不再使用的 `showErrorAlert(...)` 方法（保留 `showInfoAlert(...)`）：
```java
    private void showErrorAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
```

- [ ] **Step 3: 校验旧序列化代码无残留**

Run:
```bash
grep -rn "fxgeo\|ProjectFileManager\|ProjectData\|ObjectData\|com\.bingbaihanji\.io" fxgeometric-legacy/src || echo "OK: 旧序列化已清除"
```
Expected: 输出 `OK: 旧序列化已清除`。

- [ ] **Step 4: 运行旧模块测试**

Run: `mvn -q -o -pl fxgeometric-legacy test`
Expected: 退出码 0。

- [ ] **Step 5: Commit**

```bash
git add -A fxgeometric-legacy/src
git commit -m "删除旧 .fxgeo 二进制序列化，保存打开入口改为迁移提示"
```

---

## Task 6: `.ggb` 读写往返冒烟测试

**Files:**
- Create: `geogebra-common-jre/src/test/java/com/bingbaihanji/geo/common/jre/io/GgbRoundTripTest.java`

- [ ] **Step 1: 创建测试 `GgbRoundTripTest.java`**

```java
package com.bingbaihanji.geo.common.jre.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import org.junit.jupiter.api.Test;

import com.bingbaihanji.geo.common.jre.headless.AppCommon;
import com.bingbaihanji.geo.common.jre.headless.LocalizationCommon;
import com.bingbaihanji.geo.common.jre.headless.Utf8Control;
import com.bingbaihanji.geo.common.kernel.Kernel;
import com.bingbaihanji.geo.common.kernel.geos.GeoElement;
import com.bingbaihanji.geo.common.kernel.geos.GeoPoint;
import com.bingbaihanji.geo.common.main.settings.config.AppConfigDefault;
import com.bingbaihanji.geo.desktop.awt.AwtFactoryD;

class GgbRoundTripTest {

    private static AppCommon newApp() {
        LocalizationCommon localization = new LocalizationCommon(2);
        localization.setResourceBundleControl(new Utf8Control());
        return new AppCommon(localization, new AwtFactoryD(), new AppConfigDefault());
    }

    @Test
    void savesAndLoadsGgbArchive() throws Exception {
        AppCommon app = newApp();
        Kernel kernel = app.getKernel();
        kernel.getAlgebraProcessor().processAlgebraCommand("A=(1,2)", false);
        kernel.getAlgebraProcessor().processAlgebraCommand("B=(3,4)", false);
        kernel.getAlgebraProcessor().processAlgebraCommand("f(x)=x^2", false);
        kernel.getAlgebraProcessor().processAlgebraCommand("c=Circle(A,B)", false);

        MyXMLioJre xmlio = (MyXMLioJre) app.createXMLio(kernel.getConstruction());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        xmlio.writeGeoGebraFile(out, false);
        byte[] ggb = out.toByteArray();

        List<String> entries = new ArrayList<>();
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(ggb))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                entries.add(entry.getName());
            }
        }
        assertTrue(entries.contains("geogebra.xml"),
                "zip 中应包含 geogebra.xml，实际条目: " + entries);

        AppCommon loaded = newApp();
        Kernel loadedKernel = loaded.getKernel();
        MyXMLioJre loadedIo = (MyXMLioJre) loaded.createXMLio(loadedKernel.getConstruction());
        loadedIo.readZipFromInputStream(new ByteArrayInputStream(ggb), false);

        GeoElement pointA = loadedKernel.lookupLabel("A");
        assertNotNull(pointA, "应还原点 A");
        assertTrue(pointA instanceof GeoPoint);
        assertEquals(1.0, ((GeoPoint) pointA).getInhomX(), 1e-9);
        assertEquals(2.0, ((GeoPoint) pointA).getInhomY(), 1e-9);

        GeoElement pointB = loadedKernel.lookupLabel("B");
        assertNotNull(pointB, "应还原点 B");
        assertEquals(3.0, ((GeoPoint) pointB).getInhomX(), 1e-9);
        assertEquals(4.0, ((GeoPoint) pointB).getInhomY(), 1e-9);

        assertNotNull(loadedKernel.lookupLabel("f"), "应还原函数 f");
        assertNotNull(loadedKernel.lookupLabel("c"), "应还原圆 c");

        String xml = loaded.getXML();
        assertNotNull(xml);
        assertTrue(xml.contains("label=\"A\""), "导出的 XML 应包含对象标签 A");
        assertTrue(xml.contains("<geogebra"), "XML 应为 GeoGebra 格式");
    }
}
```

- [ ] **Step 2: 运行冒烟测试**

Run: `mvn -o -pl geogebra-common-jre -am test -Dtest=GgbRoundTripTest -DfailIfNoTests=false`
Expected: `Tests run: 1, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`。

- [ ] **Step 3: Commit**

```bash
git add geogebra-common-jre/src/test
git commit -m "新增 .ggb 读写往返冒烟测试"
```

---

## Task 7: 新建 `geogebra-canvas-javafx` 与 `gfv-desktop` 模块骨架

**Files:**
- Create: `geogebra-canvas-javafx/pom.xml`
- Create: `gfv-desktop/pom.xml`
- Modify: `pom.xml`（modules 增加这 2 个模块）

- [ ] **Step 1: 创建 `geogebra-canvas-javafx/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>com.bingbaihanji</groupId>
        <artifactId>GeoFunVis</artifactId>
        <version>1.0-SNAPSHOT</version>
    </parent>
    <artifactId>geogebra-canvas-javafx</artifactId>
    <description>基于 JavaFX Canvas 的 GeoGebra G* 绘图接口与 AwtFactory 实现（M1 开始填充）</description>
    <dependencies>
        <dependency>
            <groupId>com.bingbaihanji</groupId>
            <artifactId>geogebra-canvas-base</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>org.openjfx</groupId>
            <artifactId>javafx-graphics</artifactId>
        </dependency>
        <dependency>
            <groupId>org.openjfx</groupId>
            <artifactId>javafx-controls</artifactId>
        </dependency>
    </dependencies>
</project>
```

- [ ] **Step 2: 创建 `gfv-desktop/pom.xml`**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>
    <parent>
        <groupId>com.bingbaihanji</groupId>
        <artifactId>GeoFunVis</artifactId>
        <version>1.0-SNAPSHOT</version>
    </parent>
    <artifactId>gfv-desktop</artifactId>
    <description>GeoFunVis 桌面版 JavaFX 应用壳：主窗口、绘图区、代数区、输入栏、工具栏、菜单与对话框（移植自 GeoGebra desktop/desktop，M1 开始填充）</description>
    <dependencies>
        <dependency>
            <groupId>com.bingbaihanji</groupId>
            <artifactId>geogebra-common</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>com.bingbaihanji</groupId>
            <artifactId>geogebra-common-jre</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>com.bingbaihanji</groupId>
            <artifactId>geogebra-canvas-javafx</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>org.openjfx</groupId>
            <artifactId>javafx-graphics</artifactId>
        </dependency>
        <dependency>
            <groupId>org.openjfx</groupId>
            <artifactId>javafx-controls</artifactId>
        </dependency>
    </dependencies>
</project>
```

- [ ] **Step 3: 在根 `pom.xml` 的 `<modules>` 末尾（`fxgeometric-legacy` 之前）加入这两个模块**

```xml
        <module>geogebra-canvas-javafx</module>
        <module>gfv-desktop</module>
```

- [ ] **Step 4: 全量构建验证**

Run: `mvn -q -o clean test`
Expected: 退出码 0（所有模块编译通过；`fxgeometric-legacy` 旧测试与 `GgbRoundTripTest` 通过）。注意：`gfv-desktop` 与 `geogebra-canvas-javafx` 暂无源码，属正常。

- [ ] **Step 5: Commit**

```bash
git add pom.xml geogebra-canvas-javafx gfv-desktop
git commit -m "新增 geogebra-canvas-javafx 与 gfv-desktop 模块骨架"
```

---

## Task 8: M0 收尾校验

**Files:**
- 无新增代码

- [ ] **Step 1: 全量校验项**

Run:
```bash
# 1) 无 org.geogebra 残留
grep -rn "org\.geogebra\|org/geogebra" geogebra-*/src || echo "OK: no org.geogebra"

# 2) 无旧序列化残留
grep -rn "fxgeo\|ProjectFileManager\|ProjectData\|ObjectData" fxgeometric-legacy/src || echo "OK: no legacy io"

# 3) 每个模块 pom 均有 description
for f in $(find . -maxdepth 2 -name pom.xml -not -path "./.git/*"); do
  grep -q "<description>" "$f" || echo "缺少 description: $f"
done
echo "description 检查完成"

# 4) 全量测试
mvn -q -o clean test && echo "BUILD OK"
```
Expected: `OK: no org.geogebra`、`OK: no legacy io`、无“缺少 description”输出、`BUILD OK`。

---

## 后续阶段（概要，详细计划在各阶段启动前编写）

- **M1 主壳 + 2D 绘图区**：实现 `geogebra-canvas-javafx`（`AwtFactoryFx`、`GGraphics2DFx` 等）；`gfv-desktop` 移植 `AppD`→`GfvApp`、`GeoGebraFrame`→`GfvFrame`、`EuclidianViewD`→`EuclidianViewFx`、`EuclidianControllerD`→`EuclidianControllerFx`；接入 `.ggb` 打开/保存；亮色主题 CSS。
- **M2 经典面板**：菜单栏、工具栏、代数区、输入栏（命令行+自动补全）、样式栏、右键菜单、撤销重做、快捷键。
- **M3 对话框与设置**：属性对话框、Options 各项、工具输入对话框、偏好设置持久化、多语言切换。
- **M4 扩展视图与能力**：表格、构图协议、概率计算器、数据分析、CAS、脚本、虚拟键盘、导出。
- **M5 3D 视图**：接入 ZONEM 渲染后端，移植 3D 视图与工具。
- **M6 收尾**：兼容性/性能验收、打包、完整 parity 清单。
