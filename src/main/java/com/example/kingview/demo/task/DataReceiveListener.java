/*
 * KingView GoogleKey Biz Project
 * 版权说明 / Copyright Notice
 * 中文：版权所有，作者保留一切权利。本工程仅供研究与技术交流使用，切勿商用；如需商用，须事先取得作者书面许可。
 * EN: All rights reserved by the author. This project is provided for research and technical exchange only;
 *     any commercial use requires prior written permission from the author.
 */
package com.example.kingview.demo.task;

// 中文：异步任务完成回调：成功时传 OK 文本，失败时传含 fail 的文本，由界面据此刷新提示。
// EN: Completion callback of async tasks: OK text on success, text containing fail on error; the UI refreshes its tip from it.
public interface DataReceiveListener {
    void receive(String paramString);
}
