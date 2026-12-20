# USB 真机测试（仅主控手机安装）

手动运行 Build Android APK，选择 hardware。解压同一次运行的产物，依次安装 hardware-debug.apk 和 hardware-test.apk。两包使用临时调试签名；跨批次签名冲突时仅卸载旧的 hardwaretest 测试对，不要卸载正式版。无桌面入口。关闭其他 USB 调试工具，OPPO 需打开 OTG。用主控手机的无线 ADB，确认目标是主控机；被控机打开 USB 调试，插线后不要让其他应用接管。

在主控手机的无线 ADB shell 中执行一次，保持解锁，按屏幕提示授权、拔线、插回。每次等待最多 60 秒。

```sh
am instrument -w -r com.aoooa.adb.hardwaretest.test/com.aoooa.adb.UsbReportRunner
```

未指定 class 时运行器自动选择 USB 专项测试；追加 `-e class <完整类名>` 可改为运行指定测试类（例如 `-e class com.aoooa.adb.ImmersiveEffectTest`），仍开启覆盖率并产出同样的报告文件。

运行器自动选择 USB 专项测试并开启覆盖率。终端的 usbReportDir 显示实际路径，通常在 Android/data/com.aoooa.adb.hardwaretest/files/reports/ 下，每次单独建目录。result.txt 记录步骤和测试输出，summary.json 记录状态、耗时和错误，coverage.ec 保存原始覆盖率。JUnit 通过与覆盖率是否写成功分开判断；文件为空或缺失时查看 usbCoverageError。应用崩溃或进程被结束时可能只有部分记录。卸载前将报告复制出来。

连同本次 commit.txt 留档。用 report.txt 里的命令生成报告时将 usb.ec 换成 coverage.ec，类文件与源码须与测试包同批次。读循环无数据时的轮询也算启动，不代表已建立完整 ADB 会话。测试不执行目标设备命令。硬件任务属于同一工作流，会消耗一次 run_number。
