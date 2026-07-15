<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="预约标题" prop="reserveTitle">
        <query-autocomplete
          v-model="queryParams.reserveTitle"
          :fetcher="listReservation"
          query-field="reserveTitle"
          label-field="reserveTitle"
          :extra-fields="['applicant']"
          placeholder="请输入预约标题"
          @enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="预约人" prop="applicant">
        <query-autocomplete
          v-model="queryParams.applicant"
          :fetcher="listReservation"
          query-field="applicant"
          label-field="applicant"
          :extra-fields="['reserveTitle']"
          placeholder="请输入预约人"
          @enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="推送范围" prop="targetType">
        <el-select v-model="queryParams.targetType" placeholder="请选择推送范围" clearable style="width: 150px">
          <el-option label="全局" value="1" />
          <el-option label="指定设备" value="2" />
        </el-select>
      </el-form-item>
      <el-form-item label="设备ID" prop="targetTerminalId">
        <query-autocomplete
          v-model="queryParams.targetTerminalId"
          :fetcher="listReservation"
          query-field="targetTerminalId"
          label-field="targetTerminalId"
          :extra-fields="['reserveTitle']"
          placeholder="请输入设备ID"
          @enter="handleQuery"
        />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable style="width: 120px">
          <el-option label="正常" value="0" />
          <el-option label="停用" value="1" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="el-icon-plus"
          size="mini"
          @click="handleAdd"
          v-hasPermi="['projects:reservation:add']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="el-icon-edit"
          size="mini"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['projects:reservation:edit']"
        >修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="el-icon-delete"
          size="mini"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['projects:reservation:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['projects:reservation:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="reservationList" @selection-change="handleSelectionChange">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="预约ID" align="center" prop="reservationId" width="90" />
      <el-table-column label="预约标题" align="center" prop="reserveTitle" show-overflow-tooltip min-width="150" />
      <el-table-column label="预约人" align="center" prop="applicant" width="100" />
      <el-table-column label="开始时间" align="center" prop="reserveStartTime" width="165" />
      <el-table-column label="结束时间" align="center" prop="reserveEndTime" width="165" />
      <el-table-column label="推送范围" align="center" width="100">
        <template slot-scope="scope">
          <span>{{ scope.row.targetType === '2' ? '指定设备' : '全局' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="设备ID" align="center" prop="targetTerminalId" width="90" />
      <el-table-column label="状态" align="center" width="70">
        <template slot-scope="scope">
          <el-tag :type="scope.row.status === '0' ? 'success' : 'info'" size="mini">
            {{ scope.row.status === '0' ? '正常' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="推送" align="center" width="85">
        <template slot-scope="scope">
          <el-tag :type="scope.row.isPushed === '1' ? 'success' : 'warning'" size="mini">
            {{ scope.row.isPushed === '1' ? '已推送' : '未推送' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="推送结果" align="center" prop="lastPushResult" show-overflow-tooltip min-width="150" />
      <el-table-column label="操作" align="center" class-name="small-padding fixed-width" width="240">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-position"
            @click="handlePush(scope.row)"
            v-hasPermi="['projects:reservation:push']"
          >推送</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['projects:reservation:edit']"
          >修改</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['projects:reservation:remove']"
          >删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />

    <el-dialog :title="title" :visible.sync="open" width="760px" append-to-body destroy-on-close :close-on-click-modal="false" @close="reset">
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="预约标题" prop="reserveTitle">
              <el-input v-model="form.reserveTitle" placeholder="请输入预约标题" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="预约人" prop="applicant">
              <el-input v-model="form.applicant" placeholder="请输入预约人" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="开始时间" prop="reserveStartTime">
              <el-date-picker
                v-model="form.reserveStartTime"
                type="datetime"
                value-format="yyyy-MM-dd HH:mm:ss"
                placeholder="请选择开始时间"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束时间" prop="reserveEndTime">
              <el-date-picker
                v-model="form.reserveEndTime"
                type="datetime"
                value-format="yyyy-MM-dd HH:mm:ss"
                placeholder="请选择结束时间"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="推送范围" prop="targetType">
              <el-radio-group v-model="form.targetType" @change="handleTargetTypeChange">
                <el-radio label="1">全局</el-radio>
                <el-radio label="2">指定设备</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12" v-if="form.targetType === '2'">
            <el-form-item label="指定设备" prop="targetTerminalId">
              <el-select v-model="form.targetTerminalId" filterable placeholder="请选择设备" style="width: 100%">
                <el-option
                  v-for="item in terminalOptions"
                  :key="item.terminalId"
                  :label="item.terminalId + ' - ' + (item.deviceName || '未命名')"
                  :value="item.terminalId"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="预约内容" prop="reserveContent">
          <el-input v-model="form.reserveContent" type="textarea" :rows="4" placeholder="请输入预约内容" />
        </el-form-item>
        <el-row>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-radio-group v-model="form.status">
                <el-radio label="0">正常</el-radio>
                <el-radio label="1">停用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="备注" prop="remark">
              <el-input v-model="form.remark" placeholder="请输入备注" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listReservation, getReservation, delReservation, addReservation, updateReservation, pushReservationNow } from "@/api/projects/reservation"
import { listTerminal } from "@/api/projects/terminal"
import QueryAutocomplete from "@/components/QueryAutocomplete"

export default {
  name: "ProjectsReservation",
  components: { QueryAutocomplete },
  data() {
    return {
      loading: true,
      ids: [],
      single: true,
      multiple: true,
      showSearch: true,
      total: 0,
      reservationList: [],
      terminalOptions: [],
      title: "",
      open: false,
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        reserveTitle: null,
        applicant: null,
        targetType: null,
        targetTerminalId: null,
        status: null
      },
      form: {},
      rules: {
        reserveTitle: [
          { required: true, message: "预约标题不能为空", trigger: "blur" }
        ],
        targetType: [
          { required: true, message: "推送范围不能为空", trigger: "change" }
        ],
        targetTerminalId: [
          { required: true, message: "指定设备不能为空", trigger: "change" }
        ]
      }
    }
  },
  created() {
    this.refreshPage()
  },
  activated() {
    this.refreshPage()
  },
  methods: {
    listReservation,
    refreshPage() {
      this.getList()
      this.loadTerminalOptions()
    },
    getList() {
      this.loading = true
      listReservation(this.queryParams).then(response => {
        this.reservationList = response.rows
        this.total = response.total
        this.loading = false
      }).catch(() => {
        this.loading = false
      })
    },
    loadTerminalOptions() {
      listTerminal({ pageNum: 1, pageSize: 1000 }).then(response => {
        this.terminalOptions = response.rows || []
      })
    },
    cancel() {
      this.open = false
      this.reset()
    },
    reset() {
      this.form = {
        reservationId: null,
        reserveTitle: null,
        reserveContent: null,
        reserveStartTime: null,
        reserveEndTime: null,
        applicant: null,
        targetType: "1",
        targetTerminalId: null,
        status: "0",
        isPushed: "0",
        lastPushResult: null,
        remark: null
      }
      this.resetForm("form")
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.resetForm("queryForm")
      this.handleQuery()
    },
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.reservationId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    handleAdd() {
      this.reset()
      this.open = true
      this.title = "新增预约信息"
    },
    handleUpdate(row) {
      this.reset()
      const reservationId = row.reservationId || this.ids[0]
      getReservation(reservationId).then(response => {
        this.form = response.data
        if (!this.form.targetType) {
          this.form.targetType = "1"
        }
        if (!this.form.status) {
          this.form.status = "0"
        }
        this.open = true
        this.title = "修改预约信息"
      })
    },
    handleTargetTypeChange(val) {
      if (val !== "2") {
        this.form.targetTerminalId = null
      }
    },
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (!valid) {
          return
        }
        if (this.form.targetType !== "2") {
          this.form.targetTerminalId = null
        }
        if (this.form.reservationId != null) {
          updateReservation(this.form).then(() => {
            this.$modal.msgSuccess("修改成功")
            this.open = false
            this.getList()
          })
        } else {
          addReservation(this.form).then(() => {
            this.$modal.msgSuccess("新增成功")
            this.open = false
            this.getList()
          })
        }
      })
    },
    handleDelete(row) {
      const reservationIds = row.reservationId || this.ids
      this.$modal.confirm('是否确认删除预约信息编号为"' + reservationIds + '"的数据项？').then(() => {
        return delReservation(reservationIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    handlePush(row) {
      this.$modal.confirm('确认推送预约“' + row.reserveTitle + '”吗？').then(() => {
        return pushReservationNow(row.reservationId)
      }).then((response) => {
        const data = response.data || {}
        this.$modal.msgSuccess(`推送成功，设备数：${data.pushedCount || 0}`)
        this.getList()
      }).catch(() => {})
    },
    handleExport() {
      this.download('projects/reservation/export', {
        ...this.queryParams
      }, `projects_reservation_${new Date().getTime()}.xlsx`)
    }
  }
}
</script>
