/*
 * KingView GoogleKey Biz Project
 * 版权说明 / Copyright Notice
 * 中文：版权所有，作者保留一切权利。本工程仅供研究与技术交流使用，切勿商用；如需商用，须事先取得作者书面许可。
 * EN: All rights reserved by the author. This project is provided for research and technical exchange only;
 *     any commercial use requires prior written permission from the author.
 */
package com.example.kingview.demo;

// 中文：Google Key 写入工具的启动入口，仅把控制权交给 JavaFX：StartMain.main → GoogleKeyTool.start。
// EN: Entry point of the Google Key tool; it only hands control to JavaFX: StartMain.main -> GoogleKeyTool.start.
public class StartMain {
    public static void main(String[] args) {
        GoogleKeyTool.start(args);
    }
}
