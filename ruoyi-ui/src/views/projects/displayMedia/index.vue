<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="媒体名称" prop="mediaName">
        <query-autocomplete v-model="queryParams.mediaName" :fetcher="listDisplayMedia" query-field="mediaName" label-field="mediaName" :extra-fields="['mediaType']" placeholder="请输入媒体名称" @enter="handleQuery" />
      </el-form-item>
      <el-form-item label="媒体类型" prop="mediaType">
        <el-select v-model="queryParams.mediaType" placeholder="请选择类型" clearable style="width: 130px">
          <el-option label="图片" value="IMAGE" />
          <el-option label="视频" value="VIDEO" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5"><el-button type="primary" plain icon="el-icon-upload" size="mini" @click="handleUpload" v-hasPermi="['projects:displayMedia:add']">上传媒体</el-button></el-col>
      <el-col :span="1.5"><el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate" v-hasPermi="['projects:displayMedia:edit']">修改</el-button></el-col>
      <el-col :span="1.5"><el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['projects:displayMedia:remove']">删除</el-button></el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList" />
    </el-row>

    <el-table v-loading="loading" :data="mediaList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="编号" prop="mediaId" width="80" align="center" />
      <el-table-column label="媒体名称" prop="mediaName" min-width="180" show-overflow-tooltip />
      <el-table-column label="类型" prop="mediaType" width="90" align="center">
        <template slot-scope="scope">{{ scope.row.mediaType === 'VIDEO' ? '视频' : '图片' }}</template>
      </el-table-column>
      <el-table-column label="预览" width="150" align="center">
        <template slot-scope="scope">
          <el-image v-if="scope.row.mediaType === 'IMAGE'" :src="fileUrl(scope.row.fileUrl)" :preview-src-list="[fileUrl(scope.row.fileUrl)]" style="width: 96px; height: 54px;" fit="contain" />
          <el-link v-else :href="fileUrl(scope.row.fileUrl)" target="_blank" type="primary">查看视频</el-link>
        </template>
      </el-table-column>
      <el-table-column label="图片秒数" prop="durationSec" width="100" align="center" />
      <el-table-column label="状态" width="90" align="center">
        <template slot-scope="scope"><el-tag :type="scope.row.status === '0' ? 'success' : 'info'" size="mini">{{ scope.row.status === '0' ? '启用' : '停用' }}</el-tag></template>
      </el-table-column>
      <el-table-column label="创建时间" prop="createTime" width="160" align="center" />
      <el-table-column label="操作" width="150" align="center">
        <template slot-scope="scope">
          <el-button type="text" size="mini" icon="el-icon-edit" @click="handleUpdate(scope.row)">修改</el-button>
          <el-button type="text" size="mini" icon="el-icon-delete" @click="handleDelete(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList" />

    <el-dialog title="上传图片/视频" :visible.sync="uploadOpen" width="520px" append-to-body>
      <el-upload drag :http-request="uploadFile" :show-file-list="false" accept=".jpg,.jpeg,.png,.webp,.bmp,.mp4,.webm,.mov,.m4v,.3gp">
        <i class="el-icon-upload"></i>
        <div class="el-upload__text">将图片/视频拖到此处，或点击上传</div>
        <div class="el-upload__tip" slot="tip">支持 jpg、png、webp、mp4 等格式，视频建议使用 mp4。</div>
      </el-upload>
    </el-dialog>

    <el-dialog :title="title" :visible.sync="open" width="560px" append-to-body destroy-on-close :close-on-click-modal="false" @close="reset">
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-form-item label="媒体名称" prop="mediaName"><el-input v-model="form.mediaName" /></el-form-item>
        <el-form-item label="媒体类型" prop="mediaType"><el-input :value="form.mediaType === 'VIDEO' ? '视频' : '图片'" disabled /></el-form-item>
        <el-form-item label="文件地址" prop="fileUrl"><el-input v-model="form.fileUrl" disabled /></el-form-item>
        <el-form-item label="图片秒数" prop="durationSec"><el-input-number v-model="form.durationSec" :min="0" :max="3600" /></el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status"><el-radio label="0">启用</el-radio><el-radio label="1">停用</el-radio></el-radio-group>
        </el-form-item>
        <el-form-item label="备注" prop="remark"><el-input v-model="form.remark" /></el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确定</el-button>
        <el-button @click="open=false">取消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listDisplayMedia, getDisplayMedia, addDisplayMedia, updateDisplayMedia, delDisplayMedia, uploadDisplayMedia } from '@/api/projects/displayMedia'
import QueryAutocomplete from '@/components/QueryAutocomplete'

export default {
  name: 'DisplayMedia',
  components: { QueryAutocomplete },
  data() {
    return {
      loading: true, ids: [], single: true, multiple: true, showSearch: true, total: 0,
      mediaList: [], open: false, uploadOpen: false, title: '', form: {},
      queryParams: { pageNum: 1, pageSize: 10, mediaName: null, mediaType: null, status: null },
      rules: { mediaName: [{ required: true, message: '媒体名称不能为空', trigger: 'blur' }] }
    }
  },
  created() { this.refreshPage() },
  activated() { this.refreshPage() },
  methods: {
    listDisplayMedia,
    refreshPage() { this.getList() },
    getList() { this.loading = true; listDisplayMedia(this.queryParams).then(r => { this.mediaList = r.rows || []; this.total = r.total; this.loading = false }) },
    handleQuery() { this.queryParams.pageNum = 1; this.getList() },
    resetQuery() { this.resetForm('queryForm'); this.handleQuery() },
    handleSelectionChange(s) { this.ids = s.map(i => i.mediaId); this.single = s.length !== 1; this.multiple = !s.length },
    reset() { this.form = {}; this.$nextTick(() => { if (this.$refs.form) this.$refs.form.clearValidate() }) },
    handleUpload() { this.uploadOpen = true },
    uploadFile(option) {
      const data = new FormData(); data.append('file', option.file)
      uploadDisplayMedia(data).then(r => {
        const d = r.data || r
        this.form = { mediaName: d.mediaName, mediaType: d.mediaType, fileUrl: d.fileUrl, fileSize: d.fileSize, sha256: d.sha256, durationSec: d.durationSec, status: '0' }
        return addDisplayMedia(this.form)
      }).then(() => { this.$modal.msgSuccess('上传成功'); this.uploadOpen = false; this.getList() }).catch(() => {})
    },
    handleUpdate(row) { const id = row.mediaId || this.ids[0]; getDisplayMedia(id).then(r => { this.form = r.data; this.open = true; this.title = '修改展示媒体' }) },
    submitForm() { this.$refs.form.validate(v => { if (!v) return; updateDisplayMedia(this.form).then(() => { this.$modal.msgSuccess('保存成功'); this.open = false; this.getList() }) }) },
    handleDelete(row) { const ids = row.mediaId || this.ids; this.$modal.confirm('确认删除展示媒体编号为 "' + ids + '" 的数据项？').then(() => delDisplayMedia(ids)).then(() => { this.$modal.msgSuccess('删除成功'); this.getList() }).catch(() => {}) },
    fileUrl(url) { const v = (url || '').trim(); if (!v || v.startsWith('http') || v.startsWith('data:')) return v; const base = process.env.VUE_APP_BASE_API || ''; return base + (v.startsWith('/') ? v : '/' + v) }
  }
}
</script>
