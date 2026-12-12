# 合并覆盖率

推送 main 时，Unit Tests & Lint（tests.yml）并行运行 JVM 单测与 Lint、模拟器仪器化测试，两项均成功后生成 combined-coverage-提交号。手动运行时勾选「同时运行模拟器测试并合并覆盖率」可执行同样的流程。PR 和未勾选的手动运行只执行单测与 Lint 任务。Instrumented Tests 仍可单独手动运行。测试流程独立于 APK 发布，不等待真机操作，也不构成发布门禁。

## 补入 USB 真机数据

使用 Python 3、Java 17、已登录的 GitHub CLI 和联网环境。以下操作在仓库根目录运行，不编译 APK。RUN_ID 为同时执行两项测试的 Unit Tests & Lint 运行链接末尾的数字，不是打包编号。请在产物过期前另存两份 raw-coverage 压缩包。不同批次不要共用输入目录。

```sh
RUN_ID=替换为实际运行ID
gh run download "$RUN_ID" --pattern 'raw-coverage-*' --dir "inputs-$RUN_ID"
python3 .github/scripts/coverage.py report "inputs-$RUN_ID" "report-$RUN_ID-usb" --usb /storage/emulated/0/模专/usb.ec
```

新版真机运行器的文件名为 coverage.ec，可替换最后一个路径。真机数据仅在本地读取，不要提交进仓库。省略 --usb 可只统计云端。输出目录必须不存在。查看 summary.md、html/index.html、coverage.xml 和 combined.exec。

云端按相同提交和应用编译类 ID 合并，排除 R、BuildConfig、测试类及第三方库。真机仅取 UsbChannel 及其嵌套类，旧批次允许复用完全匹配的字节码。出现不匹配时请换用匹配的构建，不要直接相加覆盖率或跳过校验。报告只统计收集到的 JVM 字节码，不统计原生 C/C++。
