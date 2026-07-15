<template>
  <div class="app-container">
    <el-form v-show="showSearch" ref="queryForm" :model="queryParams" size="small" :inline="true" label-width="80px">
      <el-form-item label="班级名称" prop="className">
        <query-autocomplete
          v-model="queryParams.className"
          :fetcher="listClass"
          query-field="className"
          label-field="className"
          placeholder="请输入班级名称"
          @enter="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['projects:class:add']">新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate" v-hasPermi="['projects:class:edit']">修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['projects:class:remove']">删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" plain icon="el-icon-download" size="mini" @click="handleExport" v-hasPermi="['projects:class:export']">导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="classList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="班级ID" align="center" prop="classId" width="120" />
      <el-table-column label="班级名称" align="center" prop="className" />
      <el-table-column label="开班日期" align="center" prop="startDate" width="120" />
      <el-table-column label="结业日期" align="center" prop="endDate" width="120" />
      <el-table-column label="备注" align="center" prop="remark" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="200">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['projects:class:edit']">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['projects:class:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList"/>

    <el-dialog :title="title" :visible.sync="open" width="700px" append-to-body destroy-on-close :close-on-click-modal="false" @close="reset">
      <el-form ref="form" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="班级名称" prop="className">
          <el-input v-model="form.className" placeholder="请输入班级名称" />
        </el-form-item>
        <el-form-item label="开班日期" prop="startDate">
          <el-date-picker v-model="form.startDate" type="date" placeholder="选择开班日期" value-format="yyyy-MM-dd" style="width:100%" />
        </el-form-item>
        <el-form-item label="结业日期" prop="endDate">
          <el-date-picker v-model="form.endDate" type="date" placeholder="选择结业日期" value-format="yyyy-MM-dd" style="width:100%" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" placeholder="请输入备注" />
        </el-form-item>

        <el-divider v-if="form.classId" content-position="left">班级小组管理</el-divider>
        <el-form-item v-if="form.classId" label="">
          <div style="width:100%">
            <div style="margin-bottom:8px">
              <el-button type="primary" size="mini" icon="el-icon-plus" @click="addGroupRow">新增小组</el-button>
            </div>
            <el-table :data="groupTableData" border size="mini">
              <el-table-column label="小组编码" align="center" prop="groupCode" width="120">
                <template slot-scope="scope">
                  <span v-if="scope.row.edit">{{ scope.row.groupCode }}</span>
                  <el-input v-else v-model="scope.row.groupCode" size="mini" placeholder="如 G1" />
                </template>
              </el-table-column>
              <el-table-column label="小组名称" align="center" prop="groupName">
                <template slot-scope="scope">
                  <el-input v-model="scope.row.groupName" size="mini" placeholder="如 第一组" />
                </template>
              </el-table-column>
              <el-table-column label="排序" align="center" prop="sortNo" width="80">
                <template slot-scope="scope">
                  <el-input-number v-model="scope.row.sortNo" size="mini" :min="1" :controls="false" style="width:60px" />
                </template>
              </el-table-column>
              <el-table-column label="人数" align="center" prop="studentCount" width="80" />
              <el-table-column label="操作" align="center" width="140">
                <template slot-scope="scope">
                  <el-button v-if="scope.row.edit" size="mini" type="danger" icon="el-icon-delete" @click="deleteGroup(scope.row)">删除</el-button>
                  <el-button v-else size="mini" type="success" @click="saveNewGroup(scope.row)">保存</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listClass, getClass, delClass, addClass, updateClass } from "@/api/projects/classInfo"
import { listClassGroup, addClassGroup, updateClassGroup, delClassGroup } from "@/api/projects/classGroup"
import QueryAutocomplete from "@/components/QueryAutocomplete"

export default {
  name: "Class",
  components: { QueryAutocomplete },
  data() {
    return {
      loading: true, ids: [], single: true, multiple: true, showSearch: true,
      total: 0, classList: [], title: "", open: false,
      groupTableData: [],
      queryParams: { pageNum: 1, pageSize: 10, className: null },
      form: {},
      rules: {
        className: [{ required: true, message: "班级名称不能为空", trigger: "blur" }]
      }
    }
  },
  created() { this.getList() },
  activated() { this.getList() },
  methods: {
    listClass,
    getList() {
      this.loading = true
      listClass(this.queryParams).then(response => {
        this.classList = response.rows
        this.total = response.total
        this.loading = false
      })
    },
    loadGroups(classId) {
      listClassGroup({ classId }).then(response => {
        this.groupTableData = (response.rows || []).map(g => ({
          groupId: g.groupId,
          classId: g.classId,
          groupCode: g.groupCode,
          groupName: g.groupName,
          sortNo: g.sortNo,
          remark: g.remark,
          studentCount: g.studentCount,
          edit: true
        }))
      })
    },
    addGroupRow() {
      this.groupTableData.push({
        groupId: null,
        classId: this.form.classId,
        groupCode: '',
        groupName: '',
        sortNo: this.groupTableData.length + 1,
        studentCount: 0,
        edit: false
      })
    },
    saveNewGroup(row) {
      if (!row.groupCode || !row.groupName) {
        this.$modal.msgWarning("小组编码和名称不能为空")
        return
      }
      addClassGroup({ ...row, classId: this.form.classId }).then(() => {
        this.$modal.msgSuccess("新增成功")
        this.loadGroups(this.form.classId)
      })
    },
    deleteGroup(row) {
      const that = this
      this.$modal.confirm('确定删除小组 "' + row.groupCode + ' ' + row.groupName + '" 吗？如果该小组下还有学员，系统会拒绝删除。').then(() => {
        if (!row.groupId) {
          that.groupTableData = that.groupTableData.filter(item => item !== row)
          return Promise.resolve()
        }
        return delClassGroup(row.groupId)
      }).then(() => {
        that.$modal.msgSuccess("删除成功")
        that.loadGroups(that.form.classId)
      }).catch(() => {})
    },
    cancel() { this.open = false; this.reset() },
    reset() {
      this.form = { classId: null, className: null, startDate: null, endDate: null, remark: null }
      this.groupTableData = []
      this.resetForm("form")
    },
    handleQuery() { this.queryParams.pageNum = 1; this.getList() },
    resetQuery() { this.resetForm("queryForm"); this.handleQuery() },
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.classId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    handleAdd() { this.reset(); this.open = true; this.title = "添加班级" },
    handleUpdate(row) {
      this.reset()
      const classId = row.classId || this.ids
      getClass(classId).then(response => {
        this.form = response.data
        this.open = true
        this.title = "修改班级"
        this.loadGroups(classId)
      })
    },
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.classId != null) {
            const groupUpdates = this.groupTableData.filter(g => g.groupCode && g.groupName)
            let groupSaveChain = Promise.resolve()
            groupUpdates.forEach(g => {
              groupSaveChain = groupSaveChain.then(() => {
                if (g.groupId) {
                  return updateClassGroup(g)
                }
                return addClassGroup({ ...g, classId: this.form.classId })
              })
            })
            groupSaveChain.then(() => {
              return updateClass(this.form)
            }).then(() => {
              this.$modal.msgSuccess("修改成功"); this.open = false; this.getList()
            })
          } else {
            addClass(this.form).then(() => { this.$modal.msgSuccess("新增成功"); this.open = false; this.getList() })
          }
        }
      })
    },
    handleDelete(row) {
      const classIds = row.classId || this.ids
      this.$modal.confirm('是否确认删除班级编号为"' + classIds + '"的数据项？').then(() => {
        return delClass(classIds)
      }).then(() => { this.getList(); this.$modal.msgSuccess("删除成功") }).catch(() => {})
    },
    handleExport() {
      this.download('projects/class/export', { ...this.queryParams }, `class_${new Date().getTime()}.xlsx`)
    }
  }
}
</script>
