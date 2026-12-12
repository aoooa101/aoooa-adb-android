# USB 真机测试（仅主控手机安装）

手动运行 Build Android APK，选择 hardware。解压同一次运行的产物，依次安装 hardware-debug.apk 和 hardware-test.apk。两包使用临时调试签名；跨批次签名冲突时仅卸载旧的 hardwaretest 测试对，不要卸载正式版。无桌面入口。关闭其他 USB 调试工具，OPPO 需打开 OTG。用主控手机的无线 ADB，确认目标是主控机；被控机打开 USB 调试，插线后不要让其他应用接管。

在主控手机的无线 ADB shell 中一次粘贴下面整段。保持解锁，按屏幕提示授权、拔线、插回；没有拔线提示时请保持连接。每步最多等待 60 秒。记录保存在 Download 下独立目录，不覆盖之前的报告。

```sh
(
  pkg=com.aoooa.adb.hardwaretest
  dir=/sdcard/Download/usb-$(date +%Y%m%d-%H%M%S)-$$
  mkdir "$dir" || exit 1
  echo "测试记录：$dir"
  run-as "$pkg" mkdir -p files || exit 1
  ec=usb-$$-$(date +%s).ec
  am instrument -w -r -e class com.aoooa.adb.UsbHardwareTest -e unplug true -e coverage true -e coverageFile "/data/user/0/$pkg/files/$ec" "$pkg.test/androidx.test.runner.AndroidJUnitRunner" 2>&1 | tee "$dir/result.txt"
  if run-as "$pkg" cat "files/$ec" > "$dir/usb.ec" && [ -s "$dir/usb.ec" ]; then
    echo "已导出覆盖率：$dir/usb.ec"
  else
    echo '未导出有效覆盖率，请看 result.txt；空文件不可用于生成报告。'
  fi
  echo '测试是否通过以 result.txt 的 JUnit 结果为准。'
)
```

命令按主用户 0 编写。保存终端测试结果及非空 usb.ec，连同 commit.txt 留档。ec 为原始 JaCoCo 数据，不是 HTML 报告；生成报告须匹配本次未插桩类文件与源码。读循环无数据时的轮询也算启动，不代表已建立完整 ADB 会话。测试不执行目标设备命令。硬件任务属于同一工作流，会消耗一次 run_number。
