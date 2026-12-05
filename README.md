# 蛋蛋音乐 DanDanMusic

安卓 8.1（API 27）及以上，Kotlin + Jetpack Compose，界面全部由代码绘制，零图片资源。

## 云编译（推荐）
1. GitHub 新建仓库，把本目录所有文件推到 main 分支。
2. Actions 页 Build APK 工作流自动运行（也可手动 Run workflow）。
3. 编译完成后在本页 Artifacts 下载 DanDanMusic-release，解压得 app-release.apk 直接安装。

## 功能
- 在线搜索、播放（酷我 mobi.s 源，内置 DES 参数加密，常量表与已验证的 Python 版一致）
- 内置 ExoPlayer 播放，通知栏媒体控制，列表/单曲/随机循环
- 悬浮桌面歌词：卡拉OK 渐变走字、可拖动、单击出关闭按钮、字号可调
- 收藏、播放历史、自建歌单，全部本地持久化
- 视频解析：mp4/m3u8/flv/mkv/webm 直链识别 + 网页嗅探 + 自定义解析接口（设置页配置，格式 https://xxx/api?url={url}）
- 旋转唱片、发光进度条、声波指示器、页面切换动画

## 本地编译
需要 JDK 17，执行 gradle assembleRelease。
